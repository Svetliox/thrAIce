package com.thrAIce.mvp.auth.api.dto;

import com.thrAIce.mvp.auth.domain.ProjectStatus;
import jakarta.validation.constraints.NotNull;

public record ProjectStatusUpdateRequest(
		@NotNull ProjectStatus status
) {
}

