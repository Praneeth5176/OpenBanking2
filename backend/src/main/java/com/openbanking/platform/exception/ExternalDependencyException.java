package com.openbanking.platform.exception;

public class ExternalDependencyException extends BasePlatformException {

    public ExternalDependencyException(String message) {
        super("EXTERNAL_DEPENDENCY_ERROR", message);
    }
}
