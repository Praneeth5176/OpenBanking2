package com.openbanking.platform.exception;

public class InsufficientBalanceException extends BasePlatformException {
    public InsufficientBalanceException(String message) {
        super("INSUFFICIENT_BALANCE", message);
    }
}
