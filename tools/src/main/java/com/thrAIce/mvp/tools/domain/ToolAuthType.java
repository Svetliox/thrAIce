package com.thrAIce.mvp.tools.domain;

/**
 * Authentication type for external tool endpoints.
 */
public enum ToolAuthType {
	/**
	 * No authentication required (public API)
	 */
	NONE,

	/**
	 * API Key in custom header
	 * Config: { "headerName": "X-API-Key", "apiKey": "..." }
	 */
	API_KEY,

	/**
	 * Bearer token in Authorization header
	 * Config: { "token": "..." }
	 */
	BEARER,

	/**
	 * Basic authentication (username:password)
	 * Config: { "username": "...", "password": "..." }
	 */
	BASIC,

	/**
	 * OAuth2 flow (placeholder for future)
	 * Config: { "tokenUrl": "...", "clientId": "...", "clientSecret": "...", "scope": "..." }
	 */
	OAUTH2
}

