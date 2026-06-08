package com.thrAIce.mvp.gateway.api.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record GatewayExecuteResponse(
		UUID requestId,
		UUID agentId,
		UUID toolId,
		UUID projectId,
		String authorizationDecision,
		String authorizationReason,
		String requestHash,
		String responseHash,
		OffsetDateTime startedAt,
		OffsetDateTime finishedAt,
		Long durationMs,
		ToolResponse toolResponse
) {
	public record ToolResponse(
			Integer status,
			Map<String, String> headers,
			Object body,
			Boolean bodyBase64
	) {}
}

