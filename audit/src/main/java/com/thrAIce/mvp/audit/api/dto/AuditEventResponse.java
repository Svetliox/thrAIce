package com.thrAIce.mvp.audit.api.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record AuditEventResponse(
		UUID eventId,
		OffsetDateTime timestamp,
		String eventType,
		UUID projectId,
		String actorType,
		UUID actorId,
		UUID toolId,
		UUID requestId,
		String decision,
		String reasonCode,
		Long latencyMs,
		Integer httpStatus,
		Map<String, Object> metadata
) {
}

