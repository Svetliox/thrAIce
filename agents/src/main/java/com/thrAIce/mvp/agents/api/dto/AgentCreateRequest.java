package com.thrAIce.mvp.agents.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentCreateRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 10_000) String description,
		@Min(300) @Max(86400) Integer tokenExpirationSeconds
) {
}

