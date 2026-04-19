package com.openbanking.platform.exception;

public class PaymentAlreadyProcessedException extends BasePlatformException {
    public PaymentAlreadyProcessedException(String message) {
        super("PAYMENT_ALREADY_PROCESSED", message);
    }
}
