package com.thrAIce.mvp.auth.security;

import com.thrAIce.mvp.agents.domain.AgentStatus;
import com.thrAIce.mvp.agents.infrastructure.persistence.AgentRepository;
import com.thrAIce.mvp.auth.observability.AuthAuditService;
import com.thrAIce.mvp.auth.observability.RequestContext;
import com.thrAIce.mvp.common.api.ErrorResponse;
import com.thrAIce.mvp.common.api.ProjectContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JWT authentication filter for agent workloads.
 * Validates JWT and sets AgentAuthentication in SecurityContext.
 */
@RequiredArgsConstructor
@Slf4j
public class AgentJwtAuthFilter extends OncePerRequestFilter {

	private final WorkloadJwtService jwtService;
	private final AuthAuditService authAuditService;
	private final AgentRepository agentRepository;

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			@NonNull HttpServletResponse response,
			@NonNull FilterChain filterChain
	) throws ServletException, IOException {

		// Only apply to gateway endpoints
		String path = request.getRequestURI();
		if (path == null || !path.startsWith("/api/v1/gateway")) {
			filterChain.doFilter(request, response);
			return;
		}

		// Skip if already authenticated (admin might have authenticated earlier)
		if (SecurityContextHolder.getContext().getAuthentication() instanceof AgentAuthentication) {
			filterChain.doFilter(request, response);
			return;
		}

		UUID requestId = RequestContext.requireRequestId(
				request.getAttribute(RequestContext.ATTR_REQUEST_ID)
		);

		// Extract JWT from Authorization header
		String authHeader = request.getHeader("Authorization");
		if (authHeader == null || !authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
			// No JWT present - let endpoint handle 401
			filterChain.doFilter(request, response);
			return;
		}

		String token = authHeader.substring(7).trim();

		try {
			// Parse and validate JWT
			AgentJwtClaims claims = jwtService.parseAndValidate(token);

			// Ensure agent is still active
			ensureIdentityIsActive(claims.agentId());

			// Set project context
			ProjectContext.setAuthenticatedProjectId(request, claims.projectId());

			// Create authentication object
			AgentAuthentication auth = AgentAuthentication.fromJwtClaims(claims, token);
			SecurityContextHolder.getContext().setAuthentication(auth);

			// Audit successful authentication
			authAuditService.auditAuthenticationSuccess(
					requestId,
					claims.agentId(),
					claims.projectId(),
					"JWT"
			);

			log.debug("Agent authenticated via JWT: {} (project: {}, roles: {})",
					claims.agentName(), claims.projectId(), claims.roles());

			filterChain.doFilter(request, response);

		} catch (JwtValidationException e) {
			log.warn("JWT validation failed: {}", e.getMessage());
			authAuditService.auditAuthenticationFailure(requestId, "JWT", "INVALID_TOKEN");
			unauthorized(response, e.getMessage(), request);
		} catch (Exception e) {
			log.warn("JWT authentication error: {}", e.getMessage());
			authAuditService.auditAuthenticationFailure(requestId, "JWT", "AUTHENTICATION_ERROR");
			unauthorized(response, "Authentication failed", request);
		}
	}

	private void ensureIdentityIsActive(UUID agentId) {
		var agent = agentRepository.findById(agentId)
				.orElseThrow(() -> new JwtValidationException("Unknown identity"));
		if (agent.getStatus() != AgentStatus.ACTIVE) {
			throw new JwtValidationException("Identity disabled");
		}
	}

	private void unauthorized(HttpServletResponse response, String message, HttpServletRequest request)
			throws IOException {
		response.setStatus(401);
		response.setContentType("application/json");
		ErrorResponse body = new ErrorResponse(
				OffsetDateTime.now(),
				401,
				"Unauthorized",
				message,
				request.getRequestURI(),
				"UNAUTHENTICATED"
		);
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
