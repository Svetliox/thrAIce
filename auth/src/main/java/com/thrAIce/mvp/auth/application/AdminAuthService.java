package com.thrAIce.mvp.auth.application;

import com.thrAIce.mvp.auth.api.dto.AdminSessionResponse;
import com.thrAIce.mvp.auth.infrastructure.persistence.AdminUserEntity;
import com.thrAIce.mvp.auth.infrastructure.persistence.AdminUserRepository;
import com.thrAIce.mvp.auth.security.AdminAuthentication;
import com.thrAIce.mvp.auth.security.AdminTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class AdminAuthService {
	private static final String ADMIN_ROLE = "ROLE_ADMIN";

	private final AdminTokenService adminTokenService;
	private final AdminUserRepository adminUserRepository;
	private final AdminPasswordService adminPasswordService;

	public AdminAuthService(
			AdminTokenService adminTokenService,
			AdminUserRepository adminUserRepository,
			AdminPasswordService adminPasswordService
	) {
		this.adminTokenService = adminTokenService;
		this.adminUserRepository = adminUserRepository;
		this.adminPasswordService = adminPasswordService;
	}

	public AdminSessionResponse login(String submittedUsername, String submittedPassword) {
		AdminUserEntity admin = adminUserRepository.findByUsernameIgnoreCase(submittedUsername)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid admin credentials"));

		if (!"ACTIVE".equalsIgnoreCase(admin.getStatus())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin account is disabled");
		}

		if (!adminPasswordService.matches(submittedPassword, admin.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid admin credentials");
		}

		Instant expiresAt = adminTokenService.expiresAt();
		List<UUID> allowedProjectIds = parseProjectIds(admin.getAllowedProjectIdsCsv());
		String token = adminTokenService.issueToken(
				admin.getId(),
				admin.getUsername(),
				admin.getDisplayName(),
				admin.getAdminType().name(),
				allowedProjectIds,
				false,
				List.of(ADMIN_ROLE)
		);
		return toSessionResponse(token, expiresAt, admin.getId(), admin.getUsername(), admin.getDisplayName(), admin.getAdminType().name(), allowedProjectIds, false);
	}

	public AdminSessionResponse currentSession(AdminAuthentication authentication) {
		return toSessionResponse(
				null,
				null,
				authentication.getPrincipalId(),
				authentication.getUsername(),
				authentication.getDisplayName(),
				authentication.getAdminType(),
				authentication.getAllowedProjectIds(),
				authentication.isMock()
		);
	}

	private AdminSessionResponse toSessionResponse(
			String token,
			Instant expiresAt,
			java.util.UUID principalId,
			String username,
			String displayName,
			String adminType,
			List<UUID> allowedProjectIds,
			boolean mock
	) {
		return new AdminSessionResponse(
				token,
				token != null ? "Bearer" : null,
				toOffsetDateTime(expiresAt),
				new AdminSessionResponse.AdminPrincipal(principalId, username, displayName, adminType, allowedProjectIds, List.of(ADMIN_ROLE), mock)
		);
	}

	private List<UUID> parseProjectIds(String csv) {
		if (csv == null || csv.isBlank()) {
			return List.of();
		}
		return Arrays.stream(csv.split(","))
				.map(String::trim)
				.filter(v -> !v.isBlank())
				.map(UUID::fromString)
				.toList();
	}

	private OffsetDateTime toOffsetDateTime(Instant instant) {
		return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
	}
}

