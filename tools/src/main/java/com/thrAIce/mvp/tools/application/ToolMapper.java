package com.thrAIce.mvp.tools.application;

import com.thrAIce.mvp.tools.api.dto.ToolCreateRequest;
import com.thrAIce.mvp.tools.api.dto.ToolResponse;
import com.thrAIce.mvp.tools.infrastructure.persistence.ToolEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ToolMapper {

	@Mapping(target = "hasAuthConfig", expression = "java(entity.getAuthConfigEncrypted() != null && !entity.getAuthConfigEncrypted().isBlank())")
	ToolResponse toResponse(ToolEntity entity);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "projectId", ignore = true)
	@Mapping(target = "status", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "authConfigEncrypted", ignore = true) // Handled manually in service with encryption
	ToolEntity fromCreate(ToolCreateRequest request);
}
