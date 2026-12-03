package tn.enicar.soc.api_gateway.web;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class GatewayErrorWriter {

	private final ObjectMapper objectMapper;

	public GatewayErrorWriter(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public void write(HttpServletRequest request, HttpServletResponse response,
			HttpStatus status, String code, String message) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		String correlationId = String.valueOf(request.getAttribute(CorrelationIdFilter.ATTR_CORRELATION_ID));
		if ("null".equals(correlationId)) {
			correlationId = request.getHeader(CorrelationIdFilter.HEADER_CORRELATION_ID);
		}
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("timestamp", Instant.now().toString());
		body.put("status", status.value());
		body.put("code", code);
		body.put("message", message);
		body.put("path", request.getRequestURI());
		body.put("correlationId", correlationId);
		objectMapper.writeValue(response.getWriter(), body);
	}
}

