package com.thrAIce.mvp.auth.security;

import com.thrAIce.mvp.auth.infrastructure.persistence.ProjectRepository;
import com.thrAIce.mvp.auth.observability.AuthAuditService;
import com.thrAIce.mvp.auth.observability.RequestContext;
import com.thrAIce.mvp.common.api.ErrorResponse;
import com.thrAIce.mvp.common.api.ProjectContext;
import com.thrAIce.mvp.common.domain.ProjectContextMissingException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@RequiredArgsConstructor
public class AdminBearerAuthFilter extends OncePerRequestFilter {
	private final AdminTokenService adminTokenService;
	private final AuthAuditService authAuditService;
	private final ProjectRepository projectRepository;

	@Override
	protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain)
			throws ServletException, IOException {

		if (!requiresAdminEvaluation(request.getRequestURI())) {
			filterChain.doFilter(request, response);
			return;
		}

		if (SecurityContextHolder.getContext().getAuthentication() instanceof AdminAuthentication) {
			filterChain.doFilter(request, response);
			return;
		}

		String auth = request.getHeader("Authorization");
		if (auth == null || auth.isBlank() || !auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
			filterChain.doFilter(request, response);
			return;
		}

		String token = auth.substring(7).trim();
		if (token.isBlank() || token.startsWith("ak_")) {
			filterChain.doFilter(request, response);
			return;
		}

		UUID requestId = RequestContext.requireRequestId(request.getAttribute(RequestContext.ATTR_REQUEST_ID));
		try {
			AdminAuthentication authentication = adminTokenService.authenticate(token);
			UUID requestedProjectId = isSessionEndpoint(request.getRequestURI()) ? null : resolveProjectIdIfPresent(request);
			if (requestedProjectId != null && !projectRepository.existsById(requestedProjectId)) {
				forbidden(response, request, "PROJECT_NOT_FOUND");
				return;
			}
			if (!isAuthorizedForRequest(request, authentication, requestedProjectId)) {
				forbidden(response, request, "ADMIN_PROJECT_SCOPE_VIOLATION");
				return;
			}
			SecurityContextHolder.getContext().setAuthentication(authentication);
			authAuditService.auditAuthenticationSuccess(requestId, authentication.getPrincipalId(), requestedProjectId, authentication.isMock() ? "MOCK_ADMIN" : "ADMIN_TOKEN");
			filterChain.doFilter(request, response);
		} catch (AdminTokenService.TokenVerificationException e) {
			authAuditService.auditAuthenticationFailure(requestId, "ADMIN_TOKEN", "INVALID_TOKEN");
			unauthorized(response, e.getMessage(), request);
		}
	}

	private boolean requiresAdminEvaluation(String path) {
		if (path == null || path.isBlank()) {
			return false;
		}
		return path.startsWith("/api/v1/agents")
				|| path.startsWith("/api/v1/tools")
				|| path.startsWith("/api/v1/policies")
				|| path.startsWith("/api/v1/audit")
				|| path.startsWith("/api/v1/roles")
				|| path.startsWith("/api/v1/projects")
				|| path.startsWith("/api/v1/admin")
				|| path.equals("/api/v1/auth/me")
				|| path.equals("/api/v1/auth/logout");
	}

	private boolean isAuthorizedForRequest(HttpServletRequest request, AdminAuthentication authentication, UUID requestedProjectId) {
		if (authentication == null) {
			return false;
		}
		if ("GLOBAL_ADMIN".equals(authentication.getAdminType())) {
			return true;
		}
		String path = request.getRequestURI();
		if ("/api/v1/auth/me".equals(path) || "/api/v1/auth/logout".equals(path)) {
			return true;
		}
		if (path != null && path.startsWith("/api/v1/admin/projects")) {
			return false;
		}
		UUID projectId = requestedProjectId != null ? requestedProjectId : ProjectContext.requireProjectId(request, true);
		return authentication.getAllowedProjectIds().stream().anyMatch(p -> Objects.equals(p, projectId));
	}

	private UUID resolveProjectIdIfPresent(HttpServletRequest request) {
		try {
			return ProjectContext.requireProjectId(request, true);
		} catch (ProjectContextMissingException ex) {
			return null;
		}
	}

	private boolean isSessionEndpoint(String path) {
		return "/api/v1/auth/me".equals(path) || "/api/v1/auth/logout".equals(path);
	}

	private void unauthorized(HttpServletResponse response, String message, HttpServletRequest request) throws IOException {
		response.setStatus(401);
		response.setContentType("application/json");
		ErrorResponse body = new ErrorResponse(OffsetDateTime.now(), 401, "Unauthorized", message, request.getRequestURI(), "UNAUTHENTICATED");
		response.getWriter().write(toJson(body));
	}

	private void forbidden(HttpServletResponse response, HttpServletRequest request, String code) throws IOException {
		response.setStatus(403);
		response.setContentType("application/json");
		ErrorResponse body = new ErrorResponse(OffsetDateTime.now(), 403, "Forbidden", "Admin is not allowed for the requested project", request.getRequestURI(), code);
		response.getWriter().write(toJson(body));
	}

	private String toJson(ErrorResponse body) {
		return "{"
				+ "\"timestamp\":\"" + escape(body.timestamp().toString()) + "\","
				+ "\"status\":" + body.status() + ","
				+ "\"error\":\"" + escape(body.error()) + "\","
				+ "\"message\":\"" + escape(body.message()) + "\","
				+ "\"path\":\"" + escape(body.path()) + "\","
				+ "\"code\":\"" + escape(body.code()) + "\""
				+ "}";
	}

	private String escape(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}

