package com.thrAIce.mvp.common.api;

import com.thrAIce.mvp.common.domain.BadRequestException;
import com.thrAIce.mvp.common.domain.ProjectContextMismatchException;
import com.thrAIce.mvp.common.domain.ProjectContextMissingException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;
import java.util.UUID;

public final class ProjectContext {
	public static final String ATTR_PROJECT_ID = "thraice.projectId";
	public static final String HEADER_PROJECT_ID = "X-ThrAIce-Project";
	private static final String PATH_VARIABLE_PROJECT_ID = "projectId";

	private ProjectContext() {
	}

	public static void setAuthenticatedProjectId(HttpServletRequest request, UUID projectId) {
		if (request != null && projectId != null) {
			request.setAttribute(ATTR_PROJECT_ID, projectId);
		}
	}

	public static UUID requireProjectId(HttpServletRequest request, boolean allowHeaderFallback) {
		if (request == null) {
			throw new ProjectContextMissingException("PROJECT_CONTEXT_MISSING");
		}

		UUID authenticatedProjectId = asUuid(request.getAttribute(ATTR_PROJECT_ID));
		UUID pathProjectId = resolvePathProjectId(request);
		UUID headerProjectId = allowHeaderFallback ? resolveHeaderProjectId(request) : null;

		assertMatch(authenticatedProjectId, pathProjectId);
		assertMatch(authenticatedProjectId, headerProjectId);
		assertMatch(pathProjectId, headerProjectId);

		UUID resolved = firstNonNull(authenticatedProjectId, pathProjectId, headerProjectId);
		if (resolved == null) {
			throw new ProjectContextMissingException("PROJECT_CONTEXT_MISSING");
		}
		request.setAttribute(ATTR_PROJECT_ID, resolved);
		return resolved;
	}

	private static UUID resolvePathProjectId(HttpServletRequest request) {
		Object vars = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
		if (!(vars instanceof Map<?, ?> map)) {
			return null;
		}
		Object raw = map.get(PATH_VARIABLE_PROJECT_ID);
		if (!(raw instanceof String s) || s.isBlank()) {
			return null;
		}
		try {
			return UUID.fromString(s.trim());
		} catch (IllegalArgumentException ex) {
			throw new BadRequestException("Invalid projectId path variable");
		}
	}

	private static UUID resolveHeaderProjectId(HttpServletRequest request) {
		String header = request.getHeader(HEADER_PROJECT_ID);
		if (header == null || header.isBlank()) {
			return null;
		}
		try {
			return UUID.fromString(header.trim());
		} catch (IllegalArgumentException ex) {
			throw new BadRequestException("Invalid X-ThrAIce-Project header");
		}
	}

	private static UUID asUuid(Object value) {
		return value instanceof UUID uuid ? uuid : null;
	}

	private static UUID firstNonNull(UUID a, UUID b, UUID c) {
		if (a != null) return a;
		if (b != null) return b;
		return c;
	}

	private static void assertMatch(UUID left, UUID right) {
		if (left != null && right != null && !left.equals(right)) {
			throw new ProjectContextMismatchException("PROJECT_CONTEXT_MISMATCH");
		}
	}
}

