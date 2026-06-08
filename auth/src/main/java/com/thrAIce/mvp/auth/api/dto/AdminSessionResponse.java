package com.thrAIce.mvp.auth.api.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record AdminSessionResponse(
		String token,
		String tokenType,
		OffsetDateTime expiresAt,
		AdminPrincipal principal
) {
	public record AdminPrincipal(
			UUID id,
			String username,
			String displayName,
			String adminType,
			List<UUID> allowedProjectIds,
			List<String> roles,
			boolean mock
	) {
	}
}

