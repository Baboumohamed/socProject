package tn.enicar.soc.grpc_service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;

import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;

@Component
@GlobalServerInterceptor
public class InternalTokenServerInterceptor implements ServerInterceptor {

	private static final Metadata.Key<String> INTERNAL_TOKEN_KEY =
			Metadata.Key.of("x-internal-token", Metadata.ASCII_STRING_MARSHALLER);

	private final String internalToken;

	public InternalTokenServerInterceptor(
			@Value("${autoinspect.internal-token:}") String internalToken) {
		this.internalToken = internalToken == null ? "" : internalToken;
	}

	@Override
	public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
			ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
		if (!internalToken.isBlank()) {
			String supplied = headers.get(INTERNAL_TOKEN_KEY);
			if (supplied == null || !MessageDigest.isEqual(
					internalToken.getBytes(StandardCharsets.UTF_8),
					supplied.getBytes(StandardCharsets.UTF_8))) {
				call.close(Status.PERMISSION_DENIED.withDescription("Valid x-internal-token metadata is required"),
						new Metadata());
				return new ServerCall.Listener<>() {};
			}
		}
		return next.startCall(call, headers);
	}
}
