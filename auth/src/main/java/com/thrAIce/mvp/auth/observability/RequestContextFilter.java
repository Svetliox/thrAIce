package com.thrAIce.mvp.auth.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;


public class RequestContextFilter extends OncePerRequestFilter {
	public static final String HEADER_REQUEST_ID = "X-Request-Id";
	public static final String MDC_REQUEST_ID = "requestId";

	@Override
	protected void doFilterInternal(@NonNull HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		UUID requestId = ensureRequestId(request);
		response.setHeader(HEADER_REQUEST_ID, requestId.toString());
		try {
			MDC.put(MDC_REQUEST_ID, requestId.toString());
			filterChain.doFilter(request, response);
		} finally {
			MDC.remove(MDC_REQUEST_ID);
		}
	}

	private UUID ensureRequestId(HttpServletRequest request) {
		Object existing = request.getAttribute(RequestContext.ATTR_REQUEST_ID);
		if (existing instanceof UUID u) {
			return u;
		}
		String h = request.getHeader(HEADER_REQUEST_ID);
		UUID id;
		try {
			id = (h == null || h.isBlank()) ? UUID.randomUUID() : UUID.fromString(h.trim());
		} catch (Exception e) {
			id = UUID.randomUUID();
		}
		request.setAttribute(RequestContext.ATTR_REQUEST_ID, id);
		return id;
	}
}

