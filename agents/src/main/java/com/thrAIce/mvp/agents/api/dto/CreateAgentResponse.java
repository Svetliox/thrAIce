package com.thrAIce.mvp.agents.api.dto;

import com.thrAIce.mvp.agents.domain.AgentStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateAgentResponse(
		UUID id,
		String name,
		String description,
		String clientId,
		String clientSecret,
		Integer tokenExpirationSeconds,
		AgentStatus status,
		OffsetDateTime createdAt
) {
}

