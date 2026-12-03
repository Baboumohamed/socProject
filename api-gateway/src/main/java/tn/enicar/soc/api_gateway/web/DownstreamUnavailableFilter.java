package tn.enicar.soc.api_gateway.web;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class DownstreamUnavailableFilter extends OncePerRequestFilter {

	private final GatewayErrorWriter errorWriter;

	public DownstreamUnavailableFilter(GatewayErrorWriter errorWriter) {
		this.errorWriter = errorWriter;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		try {
			filterChain.doFilter(request, response);
		} catch (ResourceAccessException ex) {
			write503(request, response);
		} catch (ServletException ex) {
			Throwable cause = ex.getCause();
			while (cause != null) {
				if (cause instanceof ResourceAccessException || cause instanceof java.net.ConnectException
						|| cause instanceof java.net.SocketTimeoutException) {
					write503(request, response);
					return;
				}
				cause = cause.getCause();
			}
			throw ex;
		}
	}

	private void write503(HttpServletRequest request, HttpServletResponse response) throws IOException {
		if (!response.isCommitted()) {
			errorWriter.write(request, response, HttpStatus.SERVICE_UNAVAILABLE,
					"SERVICE_UNAVAILABLE", "Downstream service is temporarily unavailable");
		}
	}
}
