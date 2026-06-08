package com.thrAIce.mvp.common.api;

import com.thrAIce.mvp.common.domain.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class RestExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, "NOT_FOUND");
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ErrorResponse> handleConflict(ConflictException ex, HttpServletRequest request) {
		return build(HttpStatus.CONFLICT, ex.getMessage(), request, "CONFLICT");
	}

	@ExceptionHandler(BadRequestException.class)
	public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, "BAD_REQUEST");
	}

	@ExceptionHandler(ProjectContextMissingException.class)
	public ResponseEntity<ErrorResponse> handleProjectContextMissing(ProjectContextMissingException ex, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "Project context is required", request, "PROJECT_CONTEXT_MISSING");
	}

	@ExceptionHandler(ProjectContextMismatchException.class)
	public ResponseEntity<ErrorResponse> handleProjectContextMismatch(ProjectContextMismatchException ex, HttpServletRequest request) {
		return build(HttpStatus.FORBIDDEN, "Project context mismatch", request, "PROJECT_CONTEXT_MISMATCH");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		String message = ex.getBindingResult().getAllErrors().stream()
				.map(err -> {
					if (err instanceof FieldError fe) {
						return fe.getField() + ": " + fe.getDefaultMessage();
					}
					return err.getDefaultMessage();
				})
				.collect(Collectors.joining("; "));
		return build(HttpStatus.BAD_REQUEST, message, request, "VALIDATION_ERROR");
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
		// Typical causes:
		// - malformed JSON
		// - enum value not accepted
		Throwable root = ex;
		while (root.getCause() != null && root.getCause() != root) {
			root = root.getCause();
		}
		String msg = root.getMessage();
		if (msg == null || msg.isBlank()) {
			msg = "Malformed JSON request";
		}
		return build(HttpStatus.BAD_REQUEST, msg, request, "MALFORMED_JSON");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest request) {
		// Map common Spring data integrity violations to client-meaningful responses.
		HttpStatus maybe = mapIntegrityViolation(ex);
		if (maybe != null) {
			return build(maybe, buildIntegrityMessage(ex, maybe), request, maybe == HttpStatus.CONFLICT ? "CONFLICT" : "DATA_INTEGRITY_VIOLATION");
		}
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error", request, "INTERNAL_ERROR");
	}

	private HttpStatus mapIntegrityViolation(Throwable ex) {
		// Avoid direct dependency on spring-tx types in case the IDE/build cache gets out of sync.
		String cn = ex.getClass().getName();
		if (cn.equals("org.springframework.dao.DataIntegrityViolationException")
				|| cn.equals("org.hibernate.exception.ConstraintViolationException")) {
			String msg = (ex.getMessage() == null) ? "" : ex.getMessage().toLowerCase();
			if (msg.contains("duplicate key") && msg.contains("unique")) {
				return HttpStatus.CONFLICT;
			}
			return HttpStatus.BAD_REQUEST;
		}
		return null;
	}

	private String buildIntegrityMessage(Throwable ex, HttpStatus status) {
		String msg = (ex.getMessage() == null) ? "" : ex.getMessage().toLowerCase();
		if (status == HttpStatus.CONFLICT) {
			return "Conflict: unique constraint violation";
		}
		if (msg.contains("foreign key") || msg.contains("violates foreign key")) {
			return "Bad request: invalid reference (foreign key)";
		}
		return "Bad request: data integrity violation";
	}

	private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request, String code) {
		ErrorResponse body = new ErrorResponse(
				OffsetDateTime.now(),
				status.value(),
				status.getReasonPhrase(),
				message,
				request.getRequestURI(),
				code
		);
		return ResponseEntity.status(status).body(body);
	}
}
