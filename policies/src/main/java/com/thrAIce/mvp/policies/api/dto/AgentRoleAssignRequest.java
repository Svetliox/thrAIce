package com.thrAIce.mvp.policies.api.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AgentRoleAssignRequest(
		@NotNull UUID roleId
) {
}

