package com.thrAIce.mvp.auth.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TokenExchangeRequest(
		@NotBlank String grantType,
		@Size(max = 120) String clientId,
		@Size(max = 256) String clientSecret
) {
}

