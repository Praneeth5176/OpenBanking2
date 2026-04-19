package com.openbanking.platform.exception;

import java.util.List;

public class ValidationException extends BasePlatformException {

    public ValidationException(String message) {
        super("VALIDATION_ERROR", message, null);
    }

    public ValidationException(String message, List<ValidationError> errors) {
        super("VALIDATION_ERROR", message, errors);
    }
}
