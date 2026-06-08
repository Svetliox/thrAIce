package com.thrAIce.mvp.policies.application;

import com.thrAIce.mvp.policies.api.dto.RoleCreateRequest;
import com.thrAIce.mvp.policies.api.dto.RoleResponse;
import com.thrAIce.mvp.policies.api.dto.RoleUpdateRequest;
import com.thrAIce.mvp.policies.infrastructure.persistence.RoleEntity;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface RoleMapper {
	RoleResponse toResponse(RoleEntity entity);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "projectId", ignore = true)
	@Mapping(target = "status", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	RoleEntity fromCreate(RoleCreateRequest request);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "projectId", ignore = true)
	@Mapping(target = "status", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	void updateEntity(@MappingTarget RoleEntity entity, RoleUpdateRequest request);
}

