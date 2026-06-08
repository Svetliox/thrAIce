package com.thrAIce.mvp.policies.api.dto;

import com.thrAIce.mvp.policies.domain.RoleStatus;
import jakarta.validation.constraints.NotNull;

public record RoleStatusUpdateRequest(
		@NotNull RoleStatus status
) {
}

