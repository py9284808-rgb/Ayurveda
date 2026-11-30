package com.ayurvedacare.exception;

public class MultiTenantViolationException extends RuntimeException {
    public MultiTenantViolationException(String message) {
        super(message);
    }
}
