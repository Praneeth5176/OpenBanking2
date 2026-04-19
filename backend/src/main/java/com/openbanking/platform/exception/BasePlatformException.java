package com.openbanking.platform.exception;

import java.util.List;
import lombok.Getter;

@Getter
public abstract class BasePlatformException extends RuntimeException {

    private final String code;
    private final List<ValidationError> errors;

    protected BasePlatformException(String code, String message) {
        this(code, message, List.of());
    }

    protected BasePlatformException(String code, String message, List<ValidationError> errors) {
        super(message);
        this.code = code;
        this.errors = errors == null ? List.of() : List.copyOf(errors);
    }
}
