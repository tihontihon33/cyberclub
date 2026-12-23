package com.cyberclub.exception;

public class DataAccessException extends ClubException {
    public DataAccessException(String message, Throwable cause) {
        super(message, 500, cause);
    }
}
