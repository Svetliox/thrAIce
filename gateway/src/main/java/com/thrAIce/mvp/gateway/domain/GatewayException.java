package com.thrAIce.mvp.gateway.domain;

import lombok.Getter;

@Getter
public class GatewayException extends RuntimeException {
	private final GatewayErrorCode code;
	private final int httpStatus;

	public GatewayException(GatewayErrorCode code, int httpStatus, String message) {
		super(message);
		this.code = code;
		this.httpStatus = httpStatus;
	}

	public GatewayException(GatewayErrorCode code, int httpStatus, String message, Throwable cause) {
		super(message, cause);
		this.code = code;
		this.httpStatus = httpStatus;
	}
}

