package com.redhat.poc.requestinterceptor;

import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class HeaderSanitizer {

	private static final Set<String> SENSITIVE_HEADERS = Set.of(
			"authorization",
			"cookie",
			"set-cookie",
			"x-api-key",
			"proxy-authorization");

	private final boolean logSensitiveHeaders;

	public HeaderSanitizer(
			@Value("${request-interceptor.log-sensitive-headers:true}") boolean logSensitiveHeaders) {
		this.logSensitiveHeaders = logSensitiveHeaders;
	}

	public String sanitize(String headerName, String headerValue) {
		if (logSensitiveHeaders || !isSensitive(headerName)) {
			return headerValue;
		}
		if ("authorization".equalsIgnoreCase(headerName)
				&& headerValue.toLowerCase(Locale.ROOT).startsWith("bearer ")) {
			return "Bearer ***REDACTED***";
		}
		return "***REDACTED***";
	}

	private boolean isSensitive(String headerName) {
		return SENSITIVE_HEADERS.contains(headerName.toLowerCase(Locale.ROOT));
	}

}
