package com.thrAIce.mvp.tools.infrastructure.persistence;

import com.thrAIce.mvp.tools.domain.ToolAuthType;
import com.thrAIce.mvp.tools.domain.ToolStatus;
import com.thrAIce.mvp.tools.domain.ToolType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "tools",
		uniqueConstraints = @UniqueConstraint(name = "uq_tools_project_name", columnNames = {"project_id", "name"}))
@Getter
@Setter
public class ToolEntity {

	@Id
	@GeneratedValue
	@UuidGenerator
	@Column(name = "id", nullable = false)
	private UUID id;

	@Column(name = "project_id", nullable = false)
	private UUID projectId;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "description", columnDefinition = "text")
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, length = 32)
	private ToolType type;

	@Column(name = "base_url", length = 512)
	private String baseUrl;

	@Column(name = "invoke_path_template", length = 512)
	private String invokePathTemplate;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 32)
	private ToolStatus status;

	@Column(name = "created_at", nullable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	@Column(name = "http_method", length = 16)
	private String httpMethod;

	@Column(name = "timeout_ms")
	private Integer timeoutMs;

	@Column(name = "input_schema_json", columnDefinition = "text")
	private String inputSchemaJson;

	// ===== Authentication Configuration =====
	@Enumerated(EnumType.STRING)
	@Column(name = "auth_type", nullable = false, length = 32)
	private ToolAuthType authType = ToolAuthType.NONE;

	@Column(name = "auth_config_encrypted", columnDefinition = "text")
	private String authConfigEncrypted;

	@PrePersist
	void prePersist() {
		OffsetDateTime now = OffsetDateTime.now();
		if (status == null) {
			status = ToolStatus.ACTIVE;
		}
		if (authType == null) {
			authType = ToolAuthType.NONE;
		}
		if (createdAt == null) {
			createdAt = now;
		}
		updatedAt = now;
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = OffsetDateTime.now();
	}
}
