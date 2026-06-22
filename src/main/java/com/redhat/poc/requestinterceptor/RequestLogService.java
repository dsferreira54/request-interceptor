package com.redhat.poc.requestinterceptor;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RequestLogService {

	private static final Logger log = LoggerFactory.getLogger(RequestLogService.class);

	private final HeaderSanitizer headerSanitizer;

	public RequestLogService(HeaderSanitizer headerSanitizer) {
		this.headerSanitizer = headerSanitizer;
	}

	public void logInterceptedRequest(HttpServletRequest request, byte[] bodyBytes) {
		String timestamp = Instant.now().toString();
		String method = request.getMethod();
		String requestUri = request.getRequestURI();
		String path = requestUri;
		String queryString = emptyToPlaceholder(request.getQueryString());
		String remoteAddress = emptyToPlaceholder(request.getRemoteAddr());
		String headersBlock = formatHeaders(request);
		String bodyBlock = formatBody(bodyBytes);
		int bodySize = bodyBytes == null ? 0 : bodyBytes.length;

		log.info("""
				🔎================ REQUEST INTERCEPTED ================
				🕒 Timestamp: {}
				🧭 Method: {}
				🌐 Request URI: {}
				📍 Path: {}
				❓ Query String: {}
				📡 Remote Address: {}

				📬 Headers:
				{}

				📦 Body:
				{}

				📏 Body size: {} bytes

				✅ Decision: ALLOW
				📤 Response status: 200
				🔎=====================================================""",
				timestamp, method, requestUri, path, queryString, remoteAddress,
				headersBlock, bodyBlock, bodySize);
	}

	public void logHealthCheck(HttpServletRequest request) {
		log.info("💚 Health check from {} — {} {}", request.getRemoteAddr(), request.getMethod(),
				request.getRequestURI());
	}

	public void logBodyReadError(HttpServletRequest request, Exception exception) {
		log.warn("⚠️ Failed to read request body for {} {} — returning ALLOW anyway: {}",
				request.getMethod(), request.getRequestURI(), exception.getMessage());
	}

	private String formatHeaders(HttpServletRequest request) {
		List<String> headerLines = Collections.list(request.getHeaderNames()).stream()
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.map(name -> formatHeaderLine(name, request))
				.collect(Collectors.toList());

		if (headerLines.isEmpty()) {
			return "  <none>";
		}
		return headerLines.stream()
				.map(line -> "  " + line)
				.collect(Collectors.joining("\n"));
	}

	private String formatHeaderLine(String name, HttpServletRequest request) {
		Enumeration<String> values = request.getHeaders(name);
		List<String> sanitizedValues = Collections.list(values).stream()
				.map(value -> headerSanitizer.sanitize(name, value))
				.toList();

		if (sanitizedValues.size() == 1) {
			return name + ": " + sanitizedValues.get(0);
		}
		return name + ": " + String.join(", ", sanitizedValues);
	}

	private String formatBody(byte[] bodyBytes) {
		if (bodyBytes == null || bodyBytes.length == 0) {
			return "<empty>";
		}
		if (!isValidUtf8(bodyBytes)) {
			return "<binary or non UTF-8 body omitted>";
		}
		return new String(bodyBytes, StandardCharsets.UTF_8);
	}

	private boolean isValidUtf8(byte[] bodyBytes) {
		try {
			StandardCharsets.UTF_8.newDecoder()
					.onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT)
					.decode(ByteBuffer.wrap(bodyBytes));
			return true;
		}
		catch (CharacterCodingException exception) {
			return false;
		}
	}

	private String emptyToPlaceholder(String value) {
		if (value == null || value.isBlank()) {
			return "<empty>";
		}
		return value;
	}

}
