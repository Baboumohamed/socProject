package tn.enicar.soc.api_gateway.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tn.enicar.soc.api_gateway.web.CorrelationIdFilter;
import tn.enicar.soc.api_gateway.web.GatewayErrorWriter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthRateLimitFilter extends OncePerRequestFilter {

	private static final int MAX_KEYS = 10_000;
	private final int maxRequestsPerMinute;
	private final GatewayErrorWriter errorWriter;
	private final Map<String, Window> windows = new ConcurrentHashMap<>();

	public AuthRateLimitFilter(
			@Value("${autoinspect.gateway.auth-rate-limit-per-minute:60}") int maxRequestsPerMinute,
			GatewayErrorWriter errorWriter) {
		this.maxRequestsPerMinute = maxRequestsPerMinute;
		this.errorWriter = errorWriter;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		return !(path.startsWith("/api/auth/login")
				|| path.startsWith("/api/auth/register")
				|| path.startsWith("/api/auth/refresh"));
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (windows.size() > MAX_KEYS) {
			windows.clear();
		}
		String key = CorrelationIdFilter.clientIp(request) + ":" + request.getRequestURI();
		long epochMinute = Instant.now().getEpochSecond() / 60;
		Window window = windows.compute(key, (k, existing) -> {
			if (existing == null || existing.epochMinute != epochMinute) {
				return new Window(epochMinute, new AtomicInteger(1));
			}
			existing.count.incrementAndGet();
			return existing;
		});
		if (window.count.get() > maxRequestsPerMinute) {
			errorWriter.write(request, response, HttpStatus.TOO_MANY_REQUESTS,
					"RATE_LIMITED", "Too many authentication requests; please try again shortly");
			return;
		}
		filterChain.doFilter(request, response);
	}

	private record Window(long epochMinute, AtomicInteger count) {}
}

