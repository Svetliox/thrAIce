package com.thrAIce.mvp.agents.api.dto;

import com.thrAIce.mvp.agents.domain.AgentStatus;
import jakarta.validation.constraints.NotNull;

public record AgentStatusUpdateRequest(
		@NotNull AgentStatus status
) {
}

