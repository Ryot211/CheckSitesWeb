package com.bryangallardo.detector.shared;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Respuestas de error en formato RFC 9457 (Problem Details). Para los errores
 * de validación agrega qué campo falló y por qué.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(FieldError::getField, this::messageOf, (first, second) -> first));

		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "La solicitud tiene datos inválidos.");
		problem.setProperty("errors", fieldErrors);

		return handleExceptionInternal(exception, problem, headers, status, request);
	}

	private String messageOf(FieldError error) {
		return error.getDefaultMessage() == null ? "valor inválido" : error.getDefaultMessage();
	}
}
