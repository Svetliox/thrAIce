package com.thrAIce.mvp.gateway.api;

import com.thrAIce.mvp.common.api.ErrorResponse;
import com.thrAIce.mvp.gateway.domain.GatewayException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;

/**
 * Maps GatewayException to the standard API error payload.
 *
 * This keeps error formatting consistent across modules and preserves the
 * intented HTTP status codes (403/502/504/etc.) produced by the gateway.
 */
@RestControllerAdvice
public class GatewayExceptionAdvice {

	@ExceptionHandler(GatewayException.class)
	public ResponseEntity<ErrorResponse> handleGateway(GatewayException ex, HttpServletRequest request) {
		HttpStatus status = HttpStatus.resolve(ex.getHttpStatus());
		if (status == null) {
			status = HttpStatus.BAD_GATEWAY;
		}
		ErrorResponse body = new ErrorResponse(
				OffsetDateTime.now(),
				status.value(),
				status.getReasonPhrase(),
				ex.getMessage(),
				request.getRequestURI(),
				ex.getCode().name()
		);
		return ResponseEntity.status(status).body(body);
	}
}

