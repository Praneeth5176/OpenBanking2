package com.openbanking.platform.exception;

public class ForbiddenException extends BasePlatformException {

    public ForbiddenException(String message) {
        super("FORBIDDEN", message);
    }
}
