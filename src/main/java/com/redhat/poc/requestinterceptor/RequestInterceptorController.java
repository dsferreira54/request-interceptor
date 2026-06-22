package com.redhat.poc.requestinterceptor;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RequestInterceptorController {

	private static final String COMPONENT = "request-interceptor";
	private static final String MODE = "always-allow";
	private static final String DECISION = "ALLOW";

	private final RequestLogService requestLogService;

	public RequestInterceptorController(RequestLogService requestLogService) {
		this.requestLogService = requestLogService;
	}

	@GetMapping("/health")
	public ResponseEntity<Map<String, String>> health(HttpServletRequest request) {
		requestLogService.logHealthCheck(request);

		Map<String, String> body = new LinkedHashMap<>();
		body.put("status", "UP");
		body.put("component", COMPONENT);
		return ResponseEntity.ok(body);
	}

	@RequestMapping(
			value = "/**",
			method = {
					RequestMethod.GET,
					RequestMethod.POST,
					RequestMethod.PUT,
					RequestMethod.PATCH,
					RequestMethod.DELETE,
					RequestMethod.OPTIONS,
					RequestMethod.HEAD
			})
	public ResponseEntity<Map<String, Object>> intercept(HttpServletRequest request) {
		byte[] bodyBytes = readBodySafely(request);
		requestLogService.logInterceptedRequest(request, bodyBytes);
		return allowResponse();
	}

	private ResponseEntity<Map<String, Object>> allowResponse() {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("component", COMPONENT);
		body.put("mode", MODE);
		body.put("decision", DECISION);
		body.put("message", "Request intercepted and allowed by request-interceptor");
		body.put("status", 200);

		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_JSON)
				.headers(allowHeaders())
				.body(body);
	}

	private org.springframework.http.HttpHeaders allowHeaders() {
		org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
		headers.add("X-Inspected-By", COMPONENT);
		headers.add("X-Inspection-Result", "allowed");
		headers.add("X-Request-Interceptor-Mode", MODE);
		return headers;
	}

	private byte[] readBodySafely(HttpServletRequest request) {
		try (InputStream inputStream = request.getInputStream()) {
			return inputStream.readAllBytes();
		}
		catch (IOException exception) {
			requestLogService.logBodyReadError(request, exception);
			return new byte[0];
		}
	}

}
