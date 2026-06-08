package com.thrAIce.mvp.auth.security;

import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Spring Security authentication token for agent JWT authentication.
 * Roles are stored as role names (strings) from JWT claims.
 */
@Getter
public class AgentAuthentication extends AbstractAuthenticationToken {
	private final UUID agentId;
	private final UUID projectId;
	private final String agentName;
	private final List<String> roles;
	private final String jwt;

	public AgentAuthentication(
			UUID agentId,
			UUID projectId,
			String agentName,
			List<String> roles,
			String jwt,
			Collection<? extends GrantedAuthority> authorities
	) {
		super(authorities);
		this.agentId = agentId;
		this.projectId = projectId;
		this.agentName = agentName;
		this.roles = roles == null ? List.of() : List.copyOf(roles);
		this.jwt = jwt;
		setAuthenticated(true);
	}

	/**
	 * Convenience constructor that auto-converts roles to authorities
	 */
	public static AgentAuthentication fromJwtClaims(AgentJwtClaims claims, String jwt) {
		List<GrantedAuthority> authorities = claims.roles().stream()
				.map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
				.collect(Collectors.toList());

		return new AgentAuthentication(
				claims.agentId(),
				claims.projectId(),
				claims.agentName(),
				claims.roles(),
				jwt,
				authorities
		);
	}

	@Override
	public Object getCredentials() {
		return jwt;
	}

	@Override
	public Object getPrincipal() {
		return agentId;
	}

	@Override
	public String getName() {
		return agentName;
	}
}

