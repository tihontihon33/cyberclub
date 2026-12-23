package com.cyberclub.exception;

public class ClubException extends RuntimeException {
    private final int httpStatus;

    public ClubException(String message, int httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public ClubException(String message, int httpStatus, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
