package com.cyberclub.exception;

public class ValidationException extends ClubException {
    public ValidationException(String message) {
        super(message, 400);
    }
}
