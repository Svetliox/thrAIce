package com.thrAIce.mvp.auth.api;

import com.thrAIce.mvp.auth.api.dto.AdminLoginRequest;
import com.thrAIce.mvp.auth.api.dto.AdminSessionResponse;
import com.thrAIce.mvp.auth.api.dto.TokenExchangeRequest;
import com.thrAIce.mvp.auth.api.dto.TokenExchangeResponse;
import com.thrAIce.mvp.auth.application.AdminAuthService;
import com.thrAIce.mvp.auth.application.TokenExchangeService;
import com.thrAIce.mvp.auth.security.AdminAuthentication;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Human admin authentication endpoints")
public class AuthController {
	private final AdminAuthService adminAuthService;
	private final TokenExchangeService tokenExchangeService;

	@Operation(summary = "Admin login", description = "Returns a signed admin bearer token when username/password credentials are valid.")
	@PostMapping("/login")
	public AdminSessionResponse login(@Valid @RequestBody AdminLoginRequest request) {
		return adminAuthService.login(request.username(), request.password());
	}

	@Operation(summary = "Token exchange", description = "Exchanges agent client credentials for a workload JWT.")
	@PostMapping("/token")
	public TokenExchangeResponse token(@Valid @RequestBody TokenExchangeRequest request) {
		return tokenExchangeService.exchange(request);
	}

	@Operation(summary = "Current admin session", description = "Returns the authenticated admin principal for the current bearer token.")
	@GetMapping("/me")
	public AdminSessionResponse me() {
		return adminAuthService.currentSession(requireAdminAuthentication());
	}

	@Operation(summary = "Logout", description = "Stateless logout endpoint. Clients should discard their bearer token after calling it.")
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout() {
		requireAdminAuthentication();
	}

	private AdminAuthentication requireAdminAuthentication() {
		if (SecurityContextHolder.getContext().getAuthentication() instanceof AdminAuthentication authentication) {
			return authentication;
		}
		throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Admin authentication required");
	}
}

