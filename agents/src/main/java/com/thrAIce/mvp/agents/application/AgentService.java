package com.thrAIce.mvp.agents.application;

import com.thrAIce.mvp.agents.api.dto.*;
import com.thrAIce.mvp.agents.domain.AgentStatus;
import com.thrAIce.mvp.agents.infrastructure.persistence.AgentEntity;
import com.thrAIce.mvp.agents.infrastructure.persistence.AgentRepository;
import com.thrAIce.mvp.common.domain.ConflictException;
import com.thrAIce.mvp.common.domain.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AgentService {

	private final AgentRepository agentRepository;
	private final AgentMapper agentMapper;
	private final ClientCredentialsService clientCredentialsService;

	@Transactional
	public CreateAgentResponse create(UUID projectId, AgentCreateRequest request) {
		if (!agentRepository.existsProjectById(projectId)) {
			throw new NotFoundException("Project not found: " + projectId);
		}

		if (agentRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
			throw new ConflictException("Agent with name already exists: " + request.name());
		}

		AgentEntity entity = agentMapper.fromCreate(request);
		entity.setProjectId(projectId);
		entity.setStatus(AgentStatus.ACTIVE);
		entity.setClientId(generateUniqueClientId(projectId, request.name()));
		String clientSecret = clientCredentialsService.generateClientSecret();
		entity.setClientSecretHash(clientCredentialsService.hashSecret(clientSecret));
		entity.setClientSecretLastRotatedAt(java.time.OffsetDateTime.now());
		if (entity.getTokenExpirationSeconds() == null) {
			entity.setTokenExpirationSeconds(3600);
		}
		entity = agentRepository.save(entity);
		return new CreateAgentResponse(
				entity.getId(),
				entity.getName(),
				entity.getDescription(),
				entity.getClientId(),
				clientSecret,
				entity.getTokenExpirationSeconds(),
				entity.getStatus(),
				entity.getCreatedAt()
		);
	}

	@Transactional(readOnly = true)
	public Page<AgentResponse> list(UUID projectId, Pageable pageable, AgentStatus status) {
		if (status == null) {
			return agentRepository.findByProjectId(projectId, pageable).map(agentMapper::toResponse);
		}
		return agentRepository.findAllByProjectIdAndStatus(projectId, status, pageable).map(agentMapper::toResponse);
	}

	@Transactional(readOnly = true)
	public AgentResponse get(UUID projectId, UUID agentId) {
		return agentMapper.toResponse(getEntity(projectId, agentId));
	}

	@Transactional
	public AgentResponse update(UUID projectId, UUID agentId, AgentUpdateRequest request) {
		AgentEntity entity = getEntity(projectId, agentId);

		if (!entity.getName().equalsIgnoreCase(request.name())
				&& agentRepository.existsByProjectIdAndNameIgnoreCase(projectId, request.name())) {
			throw new ConflictException("Agent with name already exists: " + request.name());
		}

		agentMapper.updateEntity(entity, request);
		return agentMapper.toResponse(agentRepository.save(entity));
	}

	@Transactional
	public AgentResponse updateStatus(UUID projectId, UUID agentId, AgentStatusUpdateRequest request) {
		AgentEntity entity = getEntity(projectId, agentId);
		entity.setStatus(request.status());
		return agentMapper.toResponse(agentRepository.save(entity));
	}

	@Transactional
	public RotateClientSecretResponse rotateClientSecret(UUID projectId, UUID agentId) {
		AgentEntity entity = getEntity(projectId, agentId);
		String clientSecret = clientCredentialsService.generateClientSecret();
		java.time.OffsetDateTime rotatedAt = java.time.OffsetDateTime.now();
		entity.setClientSecretHash(clientCredentialsService.hashSecret(clientSecret));
		entity.setClientSecretLastRotatedAt(rotatedAt);
		agentRepository.save(entity);
		return new RotateClientSecretResponse(entity.getId(), entity.getClientId(), clientSecret, rotatedAt);
	}

	/**
	 * MVP soft-delete: mark as DISABLED (no hard delete to avoid future FK/integrity headaches).
	 */
	@Transactional
	public AgentResponse softDelete(UUID projectId, UUID agentId) {
		AgentEntity entity = getEntity(projectId, agentId);
		entity.setStatus(AgentStatus.DISABLED);
		return agentMapper.toResponse(agentRepository.save(entity));
	}

	private AgentEntity getEntity(UUID projectId, UUID agentId) {
		return agentRepository.findByProjectIdAndId(projectId, agentId)
				.orElseThrow(() -> new NotFoundException("Agent not found: " + agentId));
	}

	private String generateUniqueClientId(UUID projectId, String agentName) {
		for (int attempt = 0; attempt < 10; attempt++) {
			String candidate = clientCredentialsService.generateClientId(agentName);
			if (agentRepository.findByProjectIdAndClientIdIgnoreCase(projectId, candidate).isEmpty()) {
				return candidate;
			}
		}
		throw new ConflictException("Could not generate unique clientId for agent: " + agentName);
	}
}
