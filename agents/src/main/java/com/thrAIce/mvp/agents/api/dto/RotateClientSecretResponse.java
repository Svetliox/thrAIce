package com.thrAIce.mvp.agents.api.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record RotateClientSecretResponse(
		UUID agentId,
		String clientId,
		String clientSecret,
		OffsetDateTime rotatedAt
) {
}

