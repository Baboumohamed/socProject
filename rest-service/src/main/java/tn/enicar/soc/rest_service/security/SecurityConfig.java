package tn.enicar.soc.rest_service.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;
import tn.enicar.soc.rest_service.user.UserAccount;
import tn.enicar.soc.rest_service.user.UserAccountRepository;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtKeyProvider jwtKeys,
			UserAccountRepository users, InternalTokenFilter internalTokenFilter) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.addFilterBefore(internalTokenFilter, UsernamePasswordAuthenticationFilter.class)
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/refresh",
								"/api/auth/logout", "/api/auth/.well-known/jwks.json",
								"/api/docs/**", "/swagger-ui/**", "/v3/api-docs/**",
								"/actuator/health/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/public/**", "/api/packages/**", "/api/listings",
								"/api/listings/*", "/api/garages/nearby", "/api/garages/*/slots",
								"/api/garages/*/reviews", "/api/reports/categories").permitAll()
						.requestMatchers("/api/internal/**").permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.decoder(jwtKeys.decoder())
								.jwtAuthenticationConverter(jwtAuthenticationConverter(users)))
						.authenticationEntryPoint((request, response, ex) -> writeError(response,
								HttpStatus.UNAUTHORIZED, "Authentication required"))
						.accessDeniedHandler((request, response, ex) -> writeError(response,
								HttpStatus.FORBIDDEN, "Access denied")))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint((request, response, ex) -> writeError(response,
								HttpStatus.UNAUTHORIZED, "Authentication required"))
						.accessDeniedHandler((request, response, ex) -> writeError(response,
								HttpStatus.FORBIDDEN, "Access denied")))
				.build();
	}

	private static Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter(UserAccountRepository users) {
		return jwt -> {
			Long userId;
			try {
				userId = Long.parseLong(jwt.getSubject());
			} catch (NumberFormatException ex) {
				throw new BadCredentialsException("Invalid subject claim", ex);
			}
			UserAccount account = users.findById(userId)
					.orElseThrow(() -> new BadCredentialsException("Account not found"));
			if (!account.isEnabled()) {
				throw new DisabledException("Account is suspended");
			}
			return new UsernamePasswordAuthenticationToken(account, jwt, account.getAuthorities());
		};
	}

	private static void writeError(HttpServletResponse response, HttpStatus status, String detail)
			throws java.io.IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.getWriter().write("{\"status\":" + status.value()
				+ ",\"title\":\"" + status.getReasonPhrase()
				+ "\",\"detail\":\"" + detail + "\"}");
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(10);
	}
}
