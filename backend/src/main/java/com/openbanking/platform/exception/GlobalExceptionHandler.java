package com.openbanking.platform.exception;

import com.openbanking.platform.dto.response.ErrorResponse;
import com.openbanking.platform.dto.response.FieldErrorDetail;
import com.openbanking.platform.util.TraceIdHolder;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException exception) {
        return buildError(HttpStatus.NOT_FOUND, exception.getCode(), exception.getMessage(), toFieldErrors(exception.getErrors()));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException exception) {
        return buildError(HttpStatus.UNAUTHORIZED, exception.getCode(), exception.getMessage(), toFieldErrors(exception.getErrors()));
    }

    @ExceptionHandler({ForbiddenException.class, AccessDeniedException.class})
    public ResponseEntity<ErrorResponse> handleForbidden(Exception exception) {
        String message = exception instanceof ForbiddenException forbiddenException
                ? forbiddenException.getMessage()
                : "You do not have permission to perform this action.";
        String code = exception instanceof ForbiddenException forbiddenException
                ? forbiddenException.getCode()
                : "FORBIDDEN";
        return buildError(HttpStatus.FORBIDDEN, code, message, List.of());
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(ValidationException exception) {
        return buildError(HttpStatus.BAD_REQUEST, exception.getCode(), exception.getMessage(), toFieldErrors(exception.getErrors()));
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientBalance(InsufficientBalanceException exception) {
        return buildError(HttpStatus.UNPROCESSABLE_ENTITY, exception.getCode(), exception.getMessage(), List.of());
    }

    @ExceptionHandler(InvalidPaymentStateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPaymentState(InvalidPaymentStateException exception) {
        return buildError(HttpStatus.UNPROCESSABLE_ENTITY, exception.getCode(), exception.getMessage(), List.of());
    }

    @ExceptionHandler(PaymentAlreadyProcessedException.class)
    public ResponseEntity<ErrorResponse> handlePaymentAlreadyProcessed(PaymentAlreadyProcessedException exception) {
        return buildError(HttpStatus.UNPROCESSABLE_ENTITY, exception.getCode(), exception.getMessage(), List.of());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(ConflictException exception) {
        return buildError(HttpStatus.CONFLICT, exception.getCode(), exception.getMessage(), List.of());
    }

    @ExceptionHandler(ExternalDependencyException.class)
    public ResponseEntity<ErrorResponse> handleExternalDependency(ExternalDependencyException exception) {
        return buildError(HttpStatus.BAD_GATEWAY, exception.getCode(), exception.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        List<FieldErrorDetail> errors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toFieldErrorDetail)
                .toList();
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request validation failed.", errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException exception) {
        List<FieldErrorDetail> errors = exception.getConstraintViolations()
                .stream()
                .map(violation -> FieldErrorDetail.builder()
                        .field(violation.getPropertyPath().toString())
                        .reason(violation.getMessage())
                        .build())
                .toList();
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Constraint validation failed.", errors);
    }

    @ExceptionHandler({OptimisticLockException.class, org.springframework.orm.ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ErrorResponse> handleOptimisticLocking(Exception exception) {
        return buildError(
                HttpStatus.CONFLICT,
                "OPTIMISTIC_LOCK_CONFLICT",
                "The resource was modified by another request. Please retry with the latest state.",
                List.of()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        return buildError(HttpStatus.CONFLICT, "DATA_INTEGRITY_VIOLATION", "The request violates a database constraint.", List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnhandled(Exception exception) {
        log.error("Unhandled exception. traceId={}", TraceIdHolder.getTraceId(), exception);
        return buildError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred.",
                List.of()
        );
    }

    private List<FieldErrorDetail> toFieldErrors(List<ValidationError> errors) {
        return errors.stream()
                .map(error -> FieldErrorDetail.builder()
                        .field(error.field())
                        .reason(error.reason())
                        .build())
                .toList();
    }

    private FieldErrorDetail toFieldErrorDetail(FieldError fieldError) {
        return FieldErrorDetail.builder()
                .field(fieldError.getField())
                .reason(fieldError.getDefaultMessage())
                .build();
    }

    private ResponseEntity<ErrorResponse> buildError(
            HttpStatus httpStatus,
            String code,
            String message,
            List<FieldErrorDetail> errors
    ) {
        ErrorResponse response = ErrorResponse.of(
                code,
                message,
                TraceIdHolder.getTraceId(),
                errors
        );
        return ResponseEntity.status(httpStatus).body(response);
    }
}
