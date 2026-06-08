package com.thraice.sdk;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Minimal Java SDK (Phase 3.5)
 *
 * Preferred integration method: SDK-first.
 *
	 * Auth format matches server: client credentials -> JWT -> gateway execute.
 */
public final class ThraiceClient {

	private final URI baseUri;
	private final String clientId;
	private final String clientSecret;
	private final HttpClient http;
	private final ObjectMapper om;

	public ThraiceClient(URI baseUri, String clientId, String clientSecret) {
		this.baseUri = Objects.requireNonNull(baseUri);
		this.clientId = Objects.requireNonNull(clientId);
		this.clientSecret = Objects.requireNonNull(clientSecret);
		this.http = HttpClient.newBuilder()
				.followRedirects(HttpClient.Redirect.NEVER)
				.connectTimeout(Duration.ofSeconds(5))
				.build();
		this.om = new ObjectMapper();
	}

	public ExecuteResponse execute(UUID toolId, Map<String, Object> input) {
		try {
			String accessToken = exchangeToken();
			var payload = Map.of(
					"toolId", toolId,
					"input", input == null ? Map.of() : input
			);
			byte[] body = om.writeValueAsBytes(payload);
			URI uri = baseUri.resolve("/api/v1/gateway/execute");
			HttpRequest req = HttpRequest.newBuilder(uri)
					.header("Authorization", "Bearer " + accessToken)
					.header("Content-Type", "application/json")
					.timeout(Duration.ofSeconds(30))
					.POST(HttpRequest.BodyPublishers.ofByteArray(body))
					.build();
			HttpResponse<byte[]> resp = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
			if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
				return om.readValue(resp.body(), ExecuteResponse.class);
			}
			throw ThraiceException.fromHttp(resp.statusCode(), resp.body(), om);
		} catch (ThraiceException e) {
			throw e;
		} catch (Exception e) {
			throw new ThraiceException(ThraiceErrorCategory.EXECUTION_ERROR, "SDK request failed", e);
		}
	}

	private String exchangeToken() throws Exception {
		byte[] body = om.writeValueAsBytes(Map.of(
				"grantType", "client_credentials",
				"clientId", clientId,
				"clientSecret", clientSecret
		));
		HttpRequest request = HttpRequest.newBuilder(baseUri.resolve("/api/v1/auth/token"))
				.header("Content-Type", "application/json")
				.timeout(Duration.ofSeconds(10))
				.POST(HttpRequest.BodyPublishers.ofByteArray(body))
				.build();
		HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			throw ThraiceException.fromHttp(response.statusCode(), response.body(), om);
		}
		@SuppressWarnings("unchecked")
		Map<String, Object> token = om.readValue(response.body(), Map.class);
		Object accessToken = token.get("accessToken");
		if (!(accessToken instanceof String value) || value.isBlank()) {
			throw new ThraiceException(ThraiceErrorCategory.AUTH_FAILURE, "Token exchange response did not include accessToken");
		}
		return value;
	}
}

