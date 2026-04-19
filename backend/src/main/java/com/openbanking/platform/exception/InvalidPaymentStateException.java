package com.openbanking.platform.exception;

public class InvalidPaymentStateException extends BasePlatformException {
    public InvalidPaymentStateException(String message) {
        super("INVALID_PAYMENT_STATE", message);
    }
}
