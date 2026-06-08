package com.thrAIce.mvp.policies.application;

import com.thrAIce.mvp.policies.api.dto.PolicyResponse;
import com.thrAIce.mvp.policies.infrastructure.persistence.AgentToolPolicyEntity;
import com.thrAIce.mvp.policies.infrastructure.persistence.RoleToolPolicyEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PolicyMapper {

	@Mapping(target = "subjectId", source = "agentId")
	PolicyResponse toResponse(AgentToolPolicyEntity entity);

	@Mapping(target = "subjectId", source = "roleId")
	PolicyResponse toResponse(RoleToolPolicyEntity entity);
}

