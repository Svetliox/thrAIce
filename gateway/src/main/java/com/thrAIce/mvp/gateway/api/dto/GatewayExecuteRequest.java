package com.thrAIce.mvp.gateway.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

public record GatewayExecuteRequest(
			// requestId is derived from X-Request-Id / RequestContextFilter
			// agentId and projectId are derived from authenticated principal
			UUID toolId,
			@Size(max = 120, message = "toolName must be at most 120 characters")
			String toolName,
			Map<String, Object> input,
			@Valid
			GatewayExecutionOptions options
) {
	@AssertTrue(message = "Exactly one of toolId or toolName must be provided")
	public boolean hasExactlyOneToolSelector() {
		boolean hasId = toolId != null;
		boolean hasName = toolName != null && !toolName.isBlank();
		return hasId ^ hasName;
	}

	@AssertTrue(message = "toolName must not be blank")
	public boolean hasNonBlankToolNameWhenProvided() {
		return toolName == null || !toolName.isBlank();
	}

	public record GatewayExecutionOptions(
			@Min(value = 100, message = "timeoutMs must be at least 100")
			@Max(value = 30_000, message = "timeoutMs must be at most 30000")
			Integer timeoutMs,
			Boolean allowBinaryResponseBase64
	) {}
}
