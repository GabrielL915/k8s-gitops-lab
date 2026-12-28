package io.github.gabriell915.shortlink.shared.http;

import io.github.gabriell915.shortlink.shared.error.ApplicationException;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<InvalidField> errors = exception.getFieldErrors().stream()
                .map(error -> new InvalidField(error.getField(), error.getDefaultMessage()))
                .toList();
        return handleExceptionInternal(exception, invalidFields(status, errors), headers, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        List<InvalidField> errors = exception.getParameterValidationResults().stream()
                .flatMap(result -> {
                    String name =
                            Objects.requireNonNull(result.getMethodParameter().getParameterName());
                    return result.getResolvableErrors().stream()
                            .map(error -> new InvalidField(name, error.getDefaultMessage()));
                })
                .toList();
        return handleExceptionInternal(exception, invalidFields(status, errors), headers, status, request);
    }

    @ExceptionHandler
    ProblemDetail handleApplication(ApplicationException exception) {
        HttpStatus status = switch (exception.reason()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case EXPIRED -> HttpStatus.GONE;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        if (status.is5xxServerError()) {
            logger.error("Falha prevista ao atender a requisição", exception);
        }
        return ProblemDetail.forStatusAndDetail(status, exception.publicMessage());
    }

    @ExceptionHandler
    ProblemDetail handleUnexpected(Exception exception) {
        logger.error("Falha inesperada ao atender a requisição", exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível atender a requisição. Tente de novo mais tarde.");
    }

    private static ProblemDetail invalidFields(HttpStatusCode status, List<InvalidField> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Há campos inválidos na requisição.");
        problem.setProperty("errors", errors);
        return problem;
    }

    record InvalidField(String field, @Nullable String message) {}
}
