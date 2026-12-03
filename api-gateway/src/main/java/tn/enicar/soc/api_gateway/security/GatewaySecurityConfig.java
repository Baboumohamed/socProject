package tn.enicar.soc.api_gateway.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import tn.enicar.soc.api_gateway.web.GatewayErrorWriter;

@Configuration
public class GatewaySecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder,
			CorsConfigurationSource corsConfigurationSource, GatewayErrorWriter errorWriter) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.cors(cors -> cors.configurationSource(corsConfigurationSource))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.headers(headers -> headers
						.contentTypeOptions(opt -> {})
						.frameOptions(frame -> frame.deny())
						.referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/internal/**").denyAll()
						.requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/refresh",
								"/api/auth/logout", "/api/auth/.well-known/jwks.json").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/public/**", "/api/packages/**", "/api/listings", "/api/listings/*",
								"/api/garages/nearby", "/api/garages/*/slots", "/api/garages/*/reviews",
								"/api/reports/categories", "/api/notifications/stream",
								"/api/documents/*/download").permitAll()
						.requestMatchers("/graphql", "/graphiql", "/graphiql/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/ws/*.wsdl", "/ws/*.xsd").permitAll()
						.requestMatchers("/api/docs/**", "/swagger-ui/**", "/v3/api-docs/**",
								"/docs/**", "/actuator/health/**").permitAll()
						.requestMatchers("/api/admin/**").hasRole("ADMIN")
						.requestMatchers("/api/garage/**").hasRole("GARAGE")
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(jwtAuthenticationConverter()))
						.authenticationEntryPoint((request, response, ex) -> errorWriter.write(
								request, response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
								"Valid bearer authentication token is required"))
						.accessDeniedHandler((request, response, ex) -> errorWriter.write(
								request, response, HttpStatus.FORBIDDEN, "FORBIDDEN",
								"You do not have permission to access this resource")))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint((request, response, ex) -> errorWriter.write(
								request, response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
								"Valid bearer authentication token is required"))
						.accessDeniedHandler((request, response, ex) -> errorWriter.write(
								request, response, HttpStatus.FORBIDDEN, "FORBIDDEN",
								"You do not have permission to access this resource")))
				.build();
	}

	@Bean
	JwtDecoder jwtDecoder(@Value("${autoinspect.jwt.jwk-set-uri:http://localhost:8081/api/auth/.well-known/jwks.json}") String jwkSetUri) {
		return NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${autoinspect.cors.allowed-origins:http://localhost:3000,http://127.0.0.1:3000}") String allowedOrigins) {
		CorsConfiguration config = new CorsConfiguration();
		List<String> origins = Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.filter(s -> !s.isBlank())
				.toList();
		config.setAllowedOrigins(origins);
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Correlation-Id", "Idempotency-Key", "X-Idempotency-Key", "If-Match"));
		config.setExposedHeaders(List.of("X-Correlation-Id", "ETag", "Location"));
		config.setAllowCredentials(true);
		config.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

	private static JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			String role = jwt.getClaimAsString("role");
			if (role == null || role.isBlank()) {
				return List.of();
			}
			return List.of(new SimpleGrantedAuthority("ROLE_" + role));
		});
		return converter;
	}
}

