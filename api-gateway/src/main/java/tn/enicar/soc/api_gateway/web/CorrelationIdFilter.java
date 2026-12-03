package tn.enicar.soc.api_gateway.web;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

	public static final String HEADER_CORRELATION_ID = "X-Correlation-Id";
	public static final String ATTR_CORRELATION_ID = "autoinspect.correlationId";
	private static final Logger accessLog = LoggerFactory.getLogger("autoinspect.gateway.access");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String incoming = request.getHeader(HEADER_CORRELATION_ID);
		String correlationId = (incoming != null && !incoming.isBlank() && incoming.length() <= 64)
				? incoming.trim()
				: UUID.randomUUID().toString();
		request.setAttribute(ATTR_CORRELATION_ID, correlationId);
		response.setHeader(HEADER_CORRELATION_ID, correlationId);
		MDC.put("correlationId", correlationId);

		HttpServletRequest wrapped = new HttpServletRequestWrapper(request) {
			@Override
			public String getHeader(String name) {
				if (HEADER_CORRELATION_ID.equalsIgnoreCase(name)) {
					return correlationId;
				}
				return super.getHeader(name);
			}
		};

		long startNs = System.nanoTime();
		try {
			filterChain.doFilter(wrapped, response);
		} finally {
			long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
			accessLog.info("method={} path={} status={} durationMs={} correlationId={} clientIp={}",
					request.getMethod(), request.getRequestURI(), response.getStatus(),
					durationMs, correlationId, clientIp(request));
			MDC.remove("correlationId");
		}
	}

	public static String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}

