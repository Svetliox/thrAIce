package com.thrAIce.mvp.common.domain;

public class ProjectContextMissingException extends BadRequestException {
	public ProjectContextMissingException(String message) {
		super(message);
	}
}

