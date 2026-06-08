package com.thrAIce.mvp.auth.config;

import com.thrAIce.mvp.agents.infrastructure.persistence.AgentRepository;
import com.thrAIce.mvp.auth.infrastructure.persistence.ProjectRepository;
import com.thrAIce.mvp.auth.observability.AuthAuditService;
import com.thrAIce.mvp.auth.observability.RequestContextFilter;
import com.thrAIce.mvp.auth.security.AdminBearerAuthFilter;
import com.thrAIce.mvp.auth.security.AdminTokenService;
import com.thrAIce.mvp.auth.security.AgentJwtAuthFilter;
import com.thrAIce.mvp.auth.security.WorkloadJwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			AgentRepository agentRepository,
			ProjectRepository projectRepository,
			AuthAuditService authAuditService,
			AdminTokenService adminTokenService,
			WorkloadJwtService workloadJwtService,
			Environment env
	) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((request, response, authException) -> response.sendError(401))
						.accessDeniedHandler((request, response, accessDeniedException) -> response.sendError(403))
				)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/v1/auth/login").permitAll()
						.requestMatchers("/api/v1/auth/token").permitAll()
						.requestMatchers("/api/v1/auth/me", "/api/v1/auth/logout").hasRole("ADMIN")
						.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
						.requestMatchers("/api/v1/projects/**").hasRole("ADMIN")
						.requestMatchers("/api/v1/agents/**", "/api/v1/tools/**", "/api/v1/policies/**", "/api/v1/audit/**", "/api/v1/roles/**").hasRole("ADMIN")
						.requestMatchers("/api/v1/gateway/**").authenticated() // ✅ JWT authentication required
						.requestMatchers("/swagger-ui/**", "/api-docs/**", "/actuator/health/**", "/actuator/info").permitAll()
						.anyRequest().denyAll()
				)
				.addFilterBefore(new RequestContextFilter(), UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(
						new AdminBearerAuthFilter(adminTokenService, authAuditService, projectRepository),
						UsernamePasswordAuthenticationFilter.class
				);

		// JWT authentication filter - always enabled
		String jwtSecret = env.getProperty("thraice.auth.jwt.hmac-secret");
		if (jwtSecret != null && !jwtSecret.isBlank()) {
			http.addFilterBefore(
					new AgentJwtAuthFilter(workloadJwtService, authAuditService, agentRepository),
					UsernamePasswordAuthenticationFilter.class
			);
		}

		return http.build();
	}
}
