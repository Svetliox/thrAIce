package com.thrAIce.mvp.gateway.tool;

import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteRequest;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteResponse;
import com.thrAIce.mvp.gateway.domain.ExecutionContext;
import com.thrAIce.mvp.gateway.domain.GatewayErrorCode;
import com.thrAIce.mvp.gateway.domain.GatewayException;
import com.thrAIce.mvp.tools.domain.ToolType;
import com.thrAIce.mvp.tools.infrastructure.persistence.ToolEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ToolExecutionRouter {

	private final HttpToolExecutor httpToolExecutor;

	public GatewayExecuteResponse.ToolResponse executeHttpTool(ExecutionContext ctx, ToolEntity tool, GatewayExecuteRequest request) {
		if (tool.getType() == ToolType.MCP_TOOL) {
			throw new GatewayException(GatewayErrorCode.BAD_REQUEST, 400, "MCP tool execution not supported in MVP");
		}
		return httpToolExecutor.execute(ctx, tool, request);
	}
}

