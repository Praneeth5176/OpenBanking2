package com.openbanking.platform.exception;

public class ResourceNotFoundException extends BasePlatformException {

    public ResourceNotFoundException(String message) {
        super("RESOURCE_NOT_FOUND", message);
    }
}
