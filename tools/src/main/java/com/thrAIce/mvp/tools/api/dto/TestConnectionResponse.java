package com.thrAIce.mvp.tools.api.dto;

public record TestConnectionResponse(
		boolean success,
		int statusCode,
		long responseTimeMs,
		String message,
		String errorDetails
) {
}

