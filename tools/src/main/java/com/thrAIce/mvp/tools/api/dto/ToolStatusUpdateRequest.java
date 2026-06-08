package com.thrAIce.mvp.tools.api.dto;

import com.thrAIce.mvp.tools.domain.ToolStatus;
import jakarta.validation.constraints.NotNull;

public record ToolStatusUpdateRequest(
		@NotNull ToolStatus status
) {
}

