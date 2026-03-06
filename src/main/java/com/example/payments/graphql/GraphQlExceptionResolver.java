package com.example.payments.graphql;

import com.example.payments.exception.NotFoundException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.stereotype.Component;

@Component
public class GraphQlExceptionResolver extends DataFetcherExceptionResolverAdapter {
	@Override
	protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
		if (ex instanceof NotFoundException) {
			return GraphqlErrorBuilder.newError(env)
				.message(ex.getMessage())
				.errorType(graphql.ErrorType.DataFetchingException)
				.build();
		}
		return null;
	}
}
