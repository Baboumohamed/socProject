package tn.enicar.soc.graphql_service;

import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.GraphqlErrorException;

@ControllerAdvice(annotations = Controller.class)
class MarketplaceGraphQlExceptionHandler {

	@GraphQlExceptionHandler
	GraphQLError handle(GraphqlErrorException exception) {
		return GraphqlErrorBuilder.newError()
				.message(exception.getMessage())
				.errorType(ErrorType.BAD_REQUEST)
				.extensions(exception.getExtensions())
				.build();
	}
}
