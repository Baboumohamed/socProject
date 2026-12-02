package tn.enicar.soc.rest_service.api;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail duplicateResource() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A resource with that unique value already exists");
	}
}
