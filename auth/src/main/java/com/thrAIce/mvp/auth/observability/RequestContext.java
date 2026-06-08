package com.thrAIce.mvp.auth.observability;

import com.thrAIce.mvp.common.api.ProjectContext;

import java.util.UUID;

public final class RequestContext {
	public static final String ATTR_REQUEST_ID = "thraice.requestId";
	public static final String ATTR_PROJECT_ID = ProjectContext.ATTR_PROJECT_ID;

	private RequestContext() {}

	public static UUID requireRequestId(Object v) {
		if (v instanceof UUID u) return u;
		throw new IllegalStateException("requestId not initialized");
	}
}

