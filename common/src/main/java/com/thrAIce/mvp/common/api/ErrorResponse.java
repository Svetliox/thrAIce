package com.thrAIce.mvp.common.api;

import java.time.OffsetDateTime;

public record ErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        String code
) {
	public ErrorResponse(OffsetDateTime timestamp, int status, String error, String message, String path) {
		this(timestamp, status, error, message, path, null);
	}
}

