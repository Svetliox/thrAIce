package com.thrAIce.mvp.agents.api.dto;

import com.thrAIce.mvp.agents.domain.AgentStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AgentResponse(
		UUID id,
		UUID projectId,
		String name,
		String description,
		AgentStatus status,
		String clientId,
		Integer tokenExpirationSeconds,
		OffsetDateTime clientSecretLastRotatedAt,
		OffsetDateTime createdAt,
		OffsetDateTime updatedAt
) {
}
