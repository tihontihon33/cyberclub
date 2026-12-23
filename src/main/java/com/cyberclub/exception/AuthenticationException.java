package com.cyberclub.exception;

public class AuthenticationException extends ClubException {
    public AuthenticationException(String message, int httpStatus) {
        super(message, httpStatus);
    }
}
