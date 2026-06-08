package com.thrAIce.mvp.policies.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleUpdateRequest(
		@NotBlank @Size(max = 120) String name,
		@Size(max = 10_000) String description
) {
}

