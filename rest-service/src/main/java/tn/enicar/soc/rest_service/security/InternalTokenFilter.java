package tn.enicar.soc.rest_service.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class InternalTokenFilter extends OncePerRequestFilter {

	public static final String HEADER_NAME = "X-Internal-Token";
	private final String internalToken;

	public InternalTokenFilter(@Value("${autoinspect.internal-token:}") String internalToken) {
		this.internalToken = internalToken;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		return !path.startsWith("/api/internal/");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String supplied = request.getHeader(HEADER_NAME);
		if (internalToken.isBlank() || supplied == null
				|| !MessageDigest.isEqual(internalToken.getBytes(StandardCharsets.UTF_8),
						supplied.getBytes(StandardCharsets.UTF_8))) {
			response.setStatus(HttpStatus.FORBIDDEN.value());
			response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
			response.getWriter().write("{\"status\":403,\"title\":\"Forbidden\",\"detail\":\"Valid internal service token is required\"}");
			return;
		}
		filterChain.doFilter(request, response);
	}
}

