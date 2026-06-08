package com.thraice.sdk;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

public class ThraiceException extends RuntimeException {
	private final ThraiceErrorCategory category;

	public ThraiceException(ThraiceErrorCategory category, String message) {
		super(message);
		this.category = category;
	}

	public ThraiceException(ThraiceErrorCategory category, String message, Throwable cause) {
		super(message, cause);
		this.category = category;
	}

	public ThraiceErrorCategory getCategory() {
		return category;
	}

	static ThraiceException fromHttp(int status, byte[] body, ObjectMapper om) {
		String msg = body == null ? "" : new String(body, StandardCharsets.UTF_8);
		ThraiceErrorCategory cat = switch (status) {
			case 401, 403 -> ThraiceErrorCategory.AUTH_FAILURE;
			case 504 -> ThraiceErrorCategory.TOOL_TIMEOUT;
			case 502, 503 -> ThraiceErrorCategory.TOOL_UNAVAILABLE;
			default -> ThraiceErrorCategory.EXECUTION_ERROR;
		};
		return new ThraiceException(cat, "HTTP " + status + ": " + msg);
	}
}

