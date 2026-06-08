package com.thrAIce.mvp.agents.application;

import com.thrAIce.mvp.agents.api.dto.AgentCreateRequest;
import com.thrAIce.mvp.agents.api.dto.AgentResponse;
import com.thrAIce.mvp.agents.api.dto.AgentUpdateRequest;
import com.thrAIce.mvp.agents.infrastructure.persistence.AgentEntity;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface AgentMapper {

	AgentResponse toResponse(AgentEntity entity);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "projectId", ignore = true)
	@Mapping(target = "status", ignore = true)
	@Mapping(target = "clientId", ignore = true)
	@Mapping(target = "clientSecretHash", ignore = true)
	@Mapping(target = "clientSecretLastRotatedAt", ignore = true)
	@Mapping(target = "tokenExpirationSeconds", source = "tokenExpirationSeconds")
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	AgentEntity fromCreate(AgentCreateRequest request);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "projectId", ignore = true)
	@Mapping(target = "status", ignore = true)
	@Mapping(target = "clientId", ignore = true)
	@Mapping(target = "clientSecretHash", ignore = true)
	@Mapping(target = "clientSecretLastRotatedAt", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	void updateEntity(@MappingTarget AgentEntity entity, AgentUpdateRequest request);
}


