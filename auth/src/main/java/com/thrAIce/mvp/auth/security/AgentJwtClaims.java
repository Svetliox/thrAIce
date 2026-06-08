package com.thrAIce.mvp.auth.security;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Standardized JWT claims for agent authentication (RFC 7519 compliant)
 */
public record AgentJwtClaims(
	UUID agentId,
	UUID projectId,
	String agentName,
	List<String> roles,
	Instant issuedAt,
	Instant expiresAt
) {
	public boolean isExpired() {
		return Instant.now().isAfter(expiresAt);
	}

	public boolean hasRole(String role) {
		return roles.contains(role);
	}
}

