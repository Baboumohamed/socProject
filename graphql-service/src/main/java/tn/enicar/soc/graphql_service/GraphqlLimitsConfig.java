package tn.enicar.soc.graphql_service;

import java.util.List;

import org.springframework.boot.graphql.autoconfigure.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.execution.instrumentation.ChainedInstrumentation;

@Configuration
public class GraphqlLimitsConfig {

	@Bean
	GraphQlSourceBuilderCustomizer queryLimitsCustomizer() {
		return builder -> builder.configureGraphQl(graphQlBuilder ->
				graphQlBuilder.instrumentation(new ChainedInstrumentation(List.of(
						new MaxQueryDepthInstrumentation(8),
						new MaxQueryComplexityInstrumentation(150)))));
	}
}
