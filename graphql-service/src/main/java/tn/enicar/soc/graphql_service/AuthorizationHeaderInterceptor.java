package tn.enicar.soc.graphql_service;

import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;

@Component
class AuthorizationHeaderInterceptor implements WebGraphQlInterceptor {

	@Override
	public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
		String authorization = request.getHeaders().getFirst("Authorization");
		request.configureExecutionInput((input, builder) -> builder
				.graphQLContext(context -> {
					if (authorization != null) {
						context.put("authorization", authorization);
					}
				})
				.build());
		return chain.next(request);
	}
}
