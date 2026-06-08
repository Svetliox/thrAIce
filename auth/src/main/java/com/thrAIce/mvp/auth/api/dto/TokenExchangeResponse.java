package com.thrAIce.mvp.auth.api.dto;

public record TokenExchangeResponse(
		String accessToken,
		String tokenType,
		Long expiresIn
) {
}

