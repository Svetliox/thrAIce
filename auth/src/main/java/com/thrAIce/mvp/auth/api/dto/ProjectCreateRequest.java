package com.thrAIce.mvp.auth.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectCreateRequest(
		@NotBlank @Size(max = 128) String name,
		@Size(max = 1024) String description
) {
}

