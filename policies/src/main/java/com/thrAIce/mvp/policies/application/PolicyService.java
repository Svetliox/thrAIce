package com.thrAIce.mvp.policies.application;

import com.thrAIce.mvp.common.api.PageResponse;
import com.thrAIce.mvp.common.domain.BadRequestException;
import com.thrAIce.mvp.common.domain.NotFoundException;
import com.thrAIce.mvp.policies.api.dto.PolicyResponse;
import com.thrAIce.mvp.policies.api.dto.PolicyUpsertRequest;
import com.thrAIce.mvp.policies.domain.PolicyEffect;
import com.thrAIce.mvp.policies.infrastructure.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PolicyService {
	private final RoleRepository roleRepository;
	private final AgentToolPolicyRepository agentToolPolicyRepository;
	private final RoleToolPolicyRepository roleToolPolicyRepository;
	private final PolicyMapper policyMapper;
	private final PolicyConditionEvaluator policyConditionEvaluator;

	@Transactional
	public PolicyResponse upsertAgentToolPolicy(UUID projectId, UUID agentId, UUID toolId, PolicyUpsertRequest request) {
		// Existence is enforced via FK at DB level; we fail fast with a clean message where possible.
		AgentToolPolicyEntity entity = agentToolPolicyRepository.findByProjectIdAndAgentIdAndToolId(projectId, agentId, toolId)
				.orElseGet(AgentToolPolicyEntity::new);
		entity.setProjectId(projectId);
		entity.setAgentId(agentId);
		entity.setToolId(toolId);
		entity.setEffect(request.effect());
		entity.setConditionExpression(normalizeConditionExpression(request.conditionExpression()));
		entity = agentToolPolicyRepository.save(entity);
		return policyMapper.toResponse(entity);
	}

	@Transactional
	public void deleteAgentToolPolicy(UUID projectId, UUID agentId, UUID toolId) {
		agentToolPolicyRepository.deleteByProjectIdAndAgentIdAndToolId(projectId, agentId, toolId);
	}


	@Transactional(readOnly = true)
	public PageResponse<PolicyResponse> listAgentToolPolicies(UUID projectId, Pageable pageable, UUID agentId, UUID toolId) {
		Page<AgentToolPolicyEntity> page;

		if (agentId != null && toolId != null) {
			// Single-record lookup, wrapped into a stable page.
			List<AgentToolPolicyEntity> content = agentToolPolicyRepository.findByProjectIdAndAgentIdAndToolId(projectId, agentId, toolId)
					.map(List::of)
					.orElseGet(List::of);
			long total = content.size();
			// If caller requests a non-zero page, return empty content but preserve total for correctness.
			if (pageable.getOffset() > 0) {
				content = List.of();
			}
			page = new PageImpl<>(content, pageable, total);
		} else if (agentId != null) {
			page = agentToolPolicyRepository.findAllByProjectIdAndAgentId(projectId, agentId, pageable);
		} else if (toolId != null) {
			page = agentToolPolicyRepository.findAllByProjectIdAndToolId(projectId, toolId, pageable);
		} else {
			page = agentToolPolicyRepository.findAllByProjectId(projectId, pageable);
		}

		List<PolicyResponse> content = page.getContent().stream().map(policyMapper::toResponse).toList();
		return new PageResponse<>(content, page.getTotalElements(), page.getTotalPages(), page.getSize(), page.getNumber());
	}

	@Transactional
	public PolicyResponse upsertRoleToolPolicy(UUID projectId, UUID roleId, UUID toolId, PolicyUpsertRequest request) {
		// Ensure role exists (otherwise FK violation would be less friendly)
		roleRepository.findByProjectIdAndId(projectId, roleId)
				.orElseThrow(() -> new NotFoundException("Role not found: " + roleId));

		RoleToolPolicyEntity entity = roleToolPolicyRepository.findByProjectIdAndRoleIdAndToolId(projectId, roleId, toolId)
				.orElseGet(RoleToolPolicyEntity::new);
		entity.setProjectId(projectId);
		entity.setRoleId(roleId);
		entity.setToolId(toolId);
		entity.setEffect(request.effect());
		entity.setConditionExpression(normalizeConditionExpression(request.conditionExpression()));
		entity = roleToolPolicyRepository.save(entity);
		return policyMapper.toResponse(entity);
	}

	@Transactional
	public void deleteRoleToolPolicy(UUID projectId, UUID roleId, UUID toolId) {
		roleToolPolicyRepository.deleteByProjectIdAndRoleIdAndToolId(projectId, roleId, toolId);
	}

	static boolean isDeny(PolicyEffect effect) {
		return effect == PolicyEffect.DENY;
	}

	private String normalizeConditionExpression(String conditionExpression) {
		if (conditionExpression == null || conditionExpression.isBlank()) {
			return null;
		}
		String normalized = conditionExpression.trim();
		try {
			policyConditionEvaluator.validate(normalized);
		} catch (IllegalArgumentException ex) {
			throw new BadRequestException("Invalid conditionExpression: " + ex.getMessage());
		}
		return normalized;
	}
}

