package com.thrAIce.mvp.auth.application;

import com.thrAIce.mvp.agents.application.ClientCredentialsService;
import com.thrAIce.mvp.agents.domain.AgentStatus;
import com.thrAIce.mvp.agents.infrastructure.persistence.AgentEntity;
import com.thrAIce.mvp.agents.infrastructure.persistence.AgentRepository;
import com.thrAIce.mvp.auth.api.dto.TokenExchangeRequest;
import com.thrAIce.mvp.auth.api.dto.TokenExchangeResponse;
import com.thrAIce.mvp.auth.security.WorkloadJwtService;
import com.thrAIce.mvp.common.domain.BadRequestException;
import com.thrAIce.mvp.policies.infrastructure.persistence.AgentRoleRepository;
import com.thrAIce.mvp.policies.infrastructure.persistence.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TokenExchangeService {
	private final AgentRepository agentRepository;
	private final ClientCredentialsService clientCredentialsService;
	private final WorkloadJwtService workloadJwtService;
	private final AgentRoleRepository agentRoleRepository;
	private final RoleRepository roleRepository;

	public TokenExchangeResponse exchange(TokenExchangeRequest request) {
		String grant = request.grantType().trim();
		if (!"client_credentials".equalsIgnoreCase(grant)) {
			throw new BadRequestException("Unsupported grantType. Use 'client_credentials'");
		}
		return exchangeClientCredentials(request);
	}

	private TokenExchangeResponse exchangeClientCredentials(TokenExchangeRequest request) {
		if (request.clientId() == null || request.clientSecret() == null) {
			throw new BadRequestException("clientId and clientSecret are required");
		}

		String[] parts = request.clientId().split(":", 2);
		UUID projectId;
		String clientIdValue;
		if (parts.length == 2) {
			try {
				projectId = UUID.fromString(parts[0]);
			} catch (IllegalArgumentException ex) {
				throw new BadRequestException("Invalid projectId in clientId");
			}
			clientIdValue = parts[1];
		} else {
			clientIdValue = request.clientId().trim();
			AgentEntity resolved = agentRepository.findByClientIdIgnoreCase(clientIdValue)
					.orElseThrow(() -> new BadRequestException("Invalid client credentials"));
			projectId = resolved.getProjectId();
		}

		AgentEntity agent = agentRepository.findByProjectIdAndClientIdIgnoreCase(projectId, clientIdValue)
				.orElseThrow(() -> new BadRequestException("Invalid client credentials"));
		if (agent.getStatus() != AgentStatus.ACTIVE) {
			throw new BadRequestException("Agent is disabled");
		}
		if (agent.getClientSecretHash() == null
				|| !clientCredentialsService.verifySecret(request.clientSecret(), agent.getClientSecretHash())) {
			throw new BadRequestException("Invalid client credentials");
		}

		// Fetch agent's role names from database
		List<UUID> roleIds = agentRoleRepository.findAllByProjectIdAndIdAgentId(projectId, agent.getId())
				.stream()
				.map(ar -> ar.getId().getRoleId())
				.toList();

		List<String> roleNames = roleIds.isEmpty() ? List.of() :
				roleRepository.findActiveRoleNamesByProjectIdAndIds(projectId, roleIds);

		int ttlSeconds = agent.getTokenExpirationSeconds() != null ? agent.getTokenExpirationSeconds() : 3600;
		
		// Issue JWT with standardized claims including role names
		String jwt = workloadJwtService.issueAgentToken(
				agent.getId(),
				agent.getProjectId(),
				agent.getName(), // agent name
				roleNames, // role names (not IDs)
				ttlSeconds
		);
		
		return new TokenExchangeResponse(jwt, "Bearer", (long) ttlSeconds);
	}
}

