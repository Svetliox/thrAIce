package com.thrAIce.mvp.auth.security;

import lombok.Getter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
public class AdminAuthentication extends AbstractAuthenticationToken {
	private final UUID principalId;
	private final String username;
	private final String displayName;
	private final String adminType;
	private final List<UUID> allowedProjectIds;
	private final boolean mock;

	public AdminAuthentication(
			UUID principalId,
			String username,
			String displayName,
			String adminType,
			List<UUID> allowedProjectIds,
			boolean mock,
			Collection<? extends GrantedAuthority> authorities
	) {
		super(List.copyOf(authorities));
		this.principalId = principalId;
		this.username = username;
		this.displayName = displayName;
		this.adminType = adminType;
		this.allowedProjectIds = allowedProjectIds == null ? List.of() : List.copyOf(allowedProjectIds);
		this.mock = mock;
		setAuthenticated(true);
	}

	@Override
	public Object getCredentials() {
		return "";
	}

	@Override
	public Object getPrincipal() {
		return username;
	}
}

