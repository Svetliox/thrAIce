package com.thrAIce.mvp.gateway.api;

import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteRequest;
import com.thrAIce.mvp.gateway.api.dto.GatewayExecuteResponse;
import com.thrAIce.mvp.gateway.application.GatewayExecutionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/gateway")
@RequiredArgsConstructor
@Tag(name = "Gateway", description = "Execution Gateway (PEP) for tool invocation")
public class GatewayExecutionController {

	private final GatewayExecutionService gatewayExecutionService;

	@Operation(summary = "Execute tool", description = "Evaluates policy (PDP), executes tool, and returns normalized response.")
	@PostMapping("/execute")
	@ResponseStatus(HttpStatus.OK)
	public GatewayExecuteResponse execute(@Valid @RequestBody GatewayExecuteRequest request) {
		return gatewayExecutionService.execute(request);
	}
}
