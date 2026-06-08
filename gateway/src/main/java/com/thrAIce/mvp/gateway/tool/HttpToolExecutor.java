package com.thrAIce.mvp.gateway.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrAIce.mvp.common.security.CredentialEncryptionService;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteRequest;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteResponse;
import com.thrAIce.mvp.gateway.domain.ExecutionContext;
import com.thrAIce.mvp.gateway.domain.GatewayErrorCode;
import com.thrAIce.mvp.gateway.domain.GatewayException;
import com.thrAIce.mvp.tools.domain.ToolAuthType;
import com.thrAIce.mvp.tools.infrastructure.persistence.ToolEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.netty.http.client.HttpClient;

import java.net.URI;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class HttpToolExecutor {

	private static final int DEFAULT_TIMEOUT_MS = 5_000;
	private static final int MAX_TIMEOUT_MS = 30_000;
	private static final int MAX_BODY_BYTES = 256 * 1024;
	private static final int MAX_REQUEST_BYTES = 256 * 1024;

	private final CredentialEncryptionService encryptionService;
	private final WebClient webClient = WebClient.builder()
			.clientConnector(new ReactorClientHttpConnector(HttpClient.create().followRedirect(false)))
			.build();
	private final ObjectMapper objectMapper = new ObjectMapper();

	public GatewayExecuteResponse.ToolResponse execute(ExecutionContext ctx, ToolEntity tool, GatewayExecuteRequest request) {
		String baseUrl = tool.getBaseUrl();
		String path = tool.getInvokePathTemplate();
		if (baseUrl == null || baseUrl.isBlank()) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool baseUrl is not configured");
		}
		if (path == null || path.isBlank()) {
			path = "/";
		}

		String url = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
		String p = path.startsWith("/") ? path : ("/" + path);
		String fullUrl = url + p;

		URI validatedUri = validateOutboundUri(fullUrl);

		// timeout: request override > tool default > system default
		int timeoutMs = DEFAULT_TIMEOUT_MS;
		if (tool.getTimeoutMs() != null && tool.getTimeoutMs() > 0) {
			timeoutMs = tool.getTimeoutMs();
		}
		if (request.options() != null && request.options().timeoutMs() != null) {
			timeoutMs = Math.min(Math.max(request.options().timeoutMs(), 100), MAX_TIMEOUT_MS);
		}

		Map<String, Object> payload = request.input() != null ? request.input() : Map.of();
		byte[] requestBytes;
		try {
			requestBytes = objectMapper.writeValueAsBytes(payload);
		} catch (Exception e) {
			throw new GatewayException(GatewayErrorCode.BAD_REQUEST, 400, "Invalid JSON payload", e);
		}
		if (requestBytes.length > MAX_REQUEST_BYTES) {
			throw new GatewayException(GatewayErrorCode.BAD_REQUEST, 400, "Request payload too large");
		}

		HttpMethod method = HttpMethod.POST;
		if (tool.getHttpMethod() != null && !tool.getHttpMethod().isBlank()) {
			try {
				method = HttpMethod.valueOf(tool.getHttpMethod().trim().toUpperCase());
			} catch (IllegalArgumentException e) {
				throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool httpMethod is invalid: " + tool.getHttpMethod());
			}
		}

		try {
			var spec = webClient
					.method(method)
					.uri(validatedUri)
					.contentType(MediaType.APPLICATION_JSON)
					.accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_OCTET_STREAM)
					.bodyValue(requestBytes);

			// ⭐ Inject tool authentication headers
			spec = injectToolAuthentication(spec, tool);

			var responseMono = spec.exchangeToMono(clientResponse -> clientResponse.toEntity(byte[].class));

			var entity = responseMono.timeout(Duration.ofMillis(timeoutMs)).block();
			if (entity == null) {
				throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool returned no response");
			}

			int status = entity.getStatusCode().value();
			byte[] bodyBytes = entity.getBody() != null ? entity.getBody() : new byte[0];
			if (bodyBytes.length > MAX_BODY_BYTES) {
				throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool response too large");
			}
			Map<String, String> headers = new HashMap<>();
			entity.getHeaders().forEach((k, v) -> {
				if (!v.isEmpty() && headers.size() < 50) {
					headers.put(k, v.getFirst());
				}
			});

			boolean allowBase64 = request.options() != null && Boolean.TRUE.equals(request.options().allowBinaryResponseBase64());

			Object body;
			boolean base64 = false;
			MediaType ct = entity.getHeaders().getContentType();
			boolean looksJson = ct != null && (MediaType.APPLICATION_JSON.isCompatibleWith(ct) || ct.getSubtype().contains("json"));
			if (looksJson) {
				try {
					body = objectMapper.readValue(bodyBytes, Object.class);
				} catch (Exception e) {
					// fallback to string
					body = new String(bodyBytes, java.nio.charset.StandardCharsets.UTF_8);
				}
			} else {
				if (!allowBase64) {
					throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Non-JSON tool response not allowed in MVP unless allowBinaryResponseBase64=true");
				}
				body = java.util.Base64.getEncoder().encodeToString(bodyBytes);
				base64 = true;
			}

			return new GatewayExecuteResponse.ToolResponse(status, headers, body, base64);
		} catch (WebClientRequestException ex) {
			throw new GatewayException(GatewayErrorCode.TOOL_UNAVAILABLE, 502, "Tool unavailable", ex);
		} catch (RuntimeException ex) {
			// WebClient timeout typically surfaces as a RuntimeException (often due to reactor timeout).
			String type = ex.getClass().getName();
			String msg = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
			if (type.contains("Timeout") || msg.contains("timeout")) {
				throw new GatewayException(GatewayErrorCode.TOOL_TIMEOUT, 504, "Tool timed out", ex);
			}
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool execution failed", ex);
		}
	}

	private URI validateOutboundUri(String fullUrl) {
		URI uri = OutboundUrlPolicy.parseAndValidateUri(fullUrl);
		String host = uri.getHost();
		Set<String> firstIps = OutboundUrlPolicy.resolveAllIpStringsOrThrow(host);
		OutboundUrlPolicy.assertAllResolvedIpsPermitted(host, firstIps);
		OutboundUrlPolicy.assertDnsReresolutionPermitted(host, firstIps);
		return uri;
	}

	/**
	 * Inject authentication headers based on tool auth config
	 */
	private WebClient.RequestHeadersSpec<?> injectToolAuthentication(
			WebClient.RequestHeadersSpec<?> spec,
			ToolEntity tool
	) {
		if (tool.getAuthType() == null || tool.getAuthType() == ToolAuthType.NONE) {
			return spec; // No auth required
		}

		if (tool.getAuthConfigEncrypted() == null || tool.getAuthConfigEncrypted().isBlank()) {
			throw new GatewayException(
					GatewayErrorCode.TOOL_EXECUTION_FAILED,
					502,
					"Tool requires authentication but no auth config found"
			);
		}

		// Decrypt auth config
		Map<String, String> authConfig;
		try {
			authConfig = encryptionService.decrypt(tool.getAuthConfigEncrypted());
		} catch (Exception e) {
			throw new GatewayException(
					GatewayErrorCode.TOOL_EXECUTION_FAILED,
					502,
					"Failed to decrypt tool auth config",
					e
			);
		}

		// Inject headers based on auth type
		switch (tool.getAuthType()) {
			case API_KEY -> {
				String headerName = authConfig.getOrDefault("headerName", "X-API-Key");
				String apiKey = authConfig.get("apiKey");
				if (apiKey == null || apiKey.isBlank()) {
					throw new GatewayException(
							GatewayErrorCode.TOOL_EXECUTION_FAILED,
							502,
							"Tool API key not configured"
					);
				}
				return spec.header(headerName, apiKey);
			}

			case BEARER -> {
				String token = authConfig.get("token");
				if (token == null || token.isBlank()) {
					throw new GatewayException(
							GatewayErrorCode.TOOL_EXECUTION_FAILED,
							502,
							"Tool bearer token not configured"
					);
				}
				return spec.header("Authorization", "Bearer " + token);
			}

			case BASIC -> {
				String username = authConfig.get("username");
				String password = authConfig.get("password");
				if (username == null || password == null) {
					throw new GatewayException(
							GatewayErrorCode.TOOL_EXECUTION_FAILED,
							502,
							"Tool basic auth credentials not configured"
					);
				}
				String credentials = username + ":" + password;
				String encoded = Base64.getEncoder().encodeToString(credentials.getBytes());
				return spec.header("Authorization", "Basic " + encoded);
			}

			case OAUTH2 -> {
				throw new GatewayException(
						GatewayErrorCode.TOOL_EXECUTION_FAILED,
						502,
						"OAuth2 tool authentication not yet implemented"
				);
			}

			default -> {
				return spec;
			}
		}
	}
}
