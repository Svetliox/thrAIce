package com.thrAIce.mvp.gateway.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ExecutionContext(
		UUID requestId,
		UUID agentId,
		String actorType,
		UUID toolId,
		UUID projectId,
		OffsetDateTime timestamp
) {
}

