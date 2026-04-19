package com.openbanking.platform.exception;

public class UnauthorizedException extends BasePlatformException {

    public UnauthorizedException(String message) {
        super("UNAUTHORIZED", message);
    }
}
