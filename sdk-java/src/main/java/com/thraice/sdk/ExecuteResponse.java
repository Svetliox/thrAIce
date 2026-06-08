package com.thraice.sdk;

import java.util.Map;
import java.util.UUID;

/**
	 * Minimal DTO for /api/v1/gateway/execute response.
 * Kept intentionally small for Phase 3.5.
 */
public record ExecuteResponse(
		UUID requestId,
		UUID agentId,
		UUID toolId,
		UUID projectId,
		String authorizationDecision,
		String authorizationReason,
		String requestHash,
		String responseHash,
		String startedAt,
		String finishedAt,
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

