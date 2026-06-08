package com.thrAIce.mvp.auth.api.dto;

import jakarta.validation.constraints.NotBlank;

public record AdminLoginRequest(
		@NotBlank String username,
		@NotBlank String password
) {
}

