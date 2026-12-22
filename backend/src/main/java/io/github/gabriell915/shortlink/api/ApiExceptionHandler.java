package io.github.gabriell915.shortlink.api;

import io.github.gabriell915.shortlink.service.exception.LinkExpiredException;
import io.github.gabriell915.shortlink.service.exception.LinkNotFoundException;
import io.github.gabriell915.shortlink.service.exception.NoFreeCodeException;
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

    @ExceptionHandler(LinkNotFoundException.class)
    ProblemDetail handleLinkNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Link não encontrado.");
    }

    @ExceptionHandler(NoFreeCodeException.class)
    ProblemDetail handleNoFreeCode(NoFreeCodeException exception) {
        logger.error("Nenhum código livre depois de todas as tentativas", exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Não foi possível gerar um código para o link. Tente de novo em instantes.");
    }

    @ExceptionHandler(LinkExpiredException.class)
    ProblemDetail handleLinkExpired() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, "Link expirado.");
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
