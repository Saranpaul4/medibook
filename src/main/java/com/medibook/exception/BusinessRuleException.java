package com.medibook.exception;

/**
 * Thrown when a request is well-formed but breaks a booking rule
 * (slot already taken, outside working hours, cancelling a completed visit...).
 * Mapped to HTTP 409 Conflict.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
