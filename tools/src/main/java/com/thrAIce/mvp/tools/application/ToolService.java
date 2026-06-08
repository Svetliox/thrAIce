package com.thrAIce.mvp.tools.application;

import com.thrAIce.mvp.common.domain.BadRequestException;
import com.thrAIce.mvp.common.domain.ConflictException;
import com.thrAIce.mvp.common.domain.NotFoundException;
import com.thrAIce.mvp.common.security.CredentialEncryptionService;
import com.thrAIce.mvp.tools.api.dto.ToolCreateRequest;
import com.thrAIce.mvp.tools.api.dto.ToolResponse;
import com.thrAIce.mvp.tools.api.dto.ToolStatusUpdateRequest;
import com.thrAIce.mvp.tools.api.dto.ToolUpdateRequest;
import com.thrAIce.mvp.tools.domain.ToolAuthType;
import com.thrAIce.mvp.tools.domain.ToolStatus;
import com.thrAIce.mvp.tools.infrastructure.persistence.ToolEntity;
import com.thrAIce.mvp.tools.infrastructure.persistence.ToolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ToolService {

	private final ToolRepository toolRepository;
	private final ToolMapper toolMapper;
	private final CredentialEncryptionService encryptionService;

	@Transactional
	public ToolResponse create(UUID projectId, ToolCreateRequest request) {
		if (toolRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
			throw new ConflictException("Tool with name already exists: " + request.name());
		}

		// Validate auth config
		validateAuthConfig(request.authType(), request.authConfig());

		ToolEntity entity = toolMapper.fromCreate(request);
		entity.setProjectId(projectId);
		entity.setInputSchemaJson(ToolInputSchemaValidator.normalizeAndValidateSchema(request.inputSchemaJson()));

		// Encrypt auth config
		entity.setAuthType(request.authType() != null ? request.authType() : ToolAuthType.NONE);
		if (request.authConfig() != null && !request.authConfig().isEmpty()) {
			String encrypted = encryptionService.encrypt(request.authConfig());
			entity.setAuthConfigEncrypted(encrypted);
		}

		entity = toolRepository.save(entity);
		return toolMapper.toResponse(entity);
	}

	@Transactional(readOnly = true)
	public Page<ToolResponse> list(UUID projectId, Pageable pageable, ToolStatus status) {
		ToolStatus effectiveStatus = (status == null) ? ToolStatus.ACTIVE : status;
		return toolRepository.findAllByProjectIdAndStatus(projectId, effectiveStatus, pageable).map(toolMapper::toResponse);
	}

	@Transactional(readOnly = true)
	public ToolResponse get(UUID projectId, UUID toolId) {
		return toolMapper.toResponse(getEntity(projectId, toolId));
	}

	@Transactional
	public ToolResponse update(UUID projectId, UUID toolId, ToolUpdateRequest request) {
		ToolEntity entity = getEntity(projectId, toolId);

		if (!entity.getName().equalsIgnoreCase(request.name())
				&& toolRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
			throw new ConflictException("Tool with name already exists: " + request.name());
		}

		entity.setName(request.name());
		entity.setDescription(request.description());
		entity.setType(request.type());
		entity.setBaseUrl(request.baseUrl());
		entity.setInvokePathTemplate(request.invokePathTemplate());
		entity.setHttpMethod(request.httpMethod());
		entity.setTimeoutMs(request.timeoutMs());
		entity.setInputSchemaJson(ToolInputSchemaValidator.normalizeAndValidateSchema(request.inputSchemaJson()));

		// Update auth config
		if (request.authType() != null) {
			validateAuthConfig(request.authType(), request.authConfig());
			entity.setAuthType(request.authType());

			if (request.authConfig() != null && !request.authConfig().isEmpty()) {
				String encrypted = encryptionService.encrypt(request.authConfig());
				entity.setAuthConfigEncrypted(encrypted);
			} else {
				entity.setAuthConfigEncrypted(null);
			}
		}

		return toolMapper.toResponse(toolRepository.save(entity));
	}

	@Transactional
	public ToolResponse updateStatus(UUID projectId, UUID toolId, ToolStatusUpdateRequest request) {
		ToolEntity entity = getEntity(projectId, toolId);
		entity.setStatus(request.status());
		return toolMapper.toResponse(toolRepository.save(entity));
	}

	/**
	 * MVP soft-delete: mark as DISABLED (no hard delete to avoid future FK/integrity headaches).
	 */
	@Transactional
	public ToolResponse softDelete(UUID projectId, UUID toolId) {
		ToolEntity entity = getEntity(projectId, toolId);
		entity.setStatus(ToolStatus.DISABLED);
		return toolMapper.toResponse(toolRepository.save(entity));
	}

	private ToolEntity getEntity(UUID projectId, UUID toolId) {
		return toolRepository.findByProjectIdAndId(projectId, toolId)
				.orElseThrow(() -> new NotFoundException("Tool not found: " + toolId));
	}

	private void validateAuthConfig(ToolAuthType authType, Map<String, String> config) {
		if (authType == null || authType == ToolAuthType.NONE) {
			return; // No validation needed
		}

		if (config == null || config.isEmpty()) {
			throw new BadRequestException("Auth config required for auth type: " + authType);
		}

		switch (authType) {
			case API_KEY -> {
				if (!config.containsKey("apiKey")) {
					throw new BadRequestException("API_KEY auth requires 'apiKey' field");
				}
			}
			case BEARER -> {
				if (!config.containsKey("token")) {
					throw new BadRequestException("BEARER auth requires 'token' field");
				}
			}
			case BASIC -> {
				if (!config.containsKey("username") || !config.containsKey("password")) {
					throw new BadRequestException("BASIC auth requires 'username' and 'password' fields");
				}
			}
			case OAUTH2 -> {
				throw new BadRequestException("OAUTH2 auth not yet implemented");
			}
		}
	}

	/**
	 * Test tool connection by validating configuration and decrypting auth credentials.
	 * Note: This validates config only, does not make actual HTTP call (to avoid circular dependencies).
	 * Real HTTP testing should be done through Gateway execute endpoint.
	 */
	@Transactional(readOnly = true)
	public com.thrAIce.mvp.tools.api.dto.TestConnectionResponse testConnection(UUID projectId, UUID toolId) {
		ToolEntity tool = getEntity(projectId, toolId);

		// Validate base URL
		if (tool.getBaseUrl() == null || tool.getBaseUrl().isBlank()) {
			return new com.thrAIce.mvp.tools.api.dto.TestConnectionResponse(
					false, 0, 0,
					"Tool base URL not configured",
					null
			);
		}

		// Validate auth config if auth is required
		if (tool.getAuthType() != null && tool.getAuthType() != ToolAuthType.NONE) {
			if (tool.getAuthConfigEncrypted() == null || tool.getAuthConfigEncrypted().isBlank()) {
				return new com.thrAIce.mvp.tools.api.dto.TestConnectionResponse(
						false, 0, 0,
						"Tool requires authentication but no auth config found",
						null
				);
			}

			// Try to decrypt config to validate it's valid
			try {
				Map<String, String> authConfig = encryptionService.decrypt(tool.getAuthConfigEncrypted());
				validateAuthConfig(tool.getAuthType(), authConfig);
			} catch (Exception e) {
				return new com.thrAIce.mvp.tools.api.dto.TestConnectionResponse(
						false, 0, 0,
						"Invalid or corrupted auth configuration",
						e.getMessage()
				);
			}
		}

		return new com.thrAIce.mvp.tools.api.dto.TestConnectionResponse(
				true, 200, 0,
				"Tool configuration is valid (actual HTTP test should be done via Gateway)",
				null
		);
	}
}
