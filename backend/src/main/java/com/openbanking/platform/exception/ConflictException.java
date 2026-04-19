package com.openbanking.platform.exception;

public class ConflictException extends BasePlatformException {

    public ConflictException(String message) {
        super("CONFLICT", message);
    }
}
