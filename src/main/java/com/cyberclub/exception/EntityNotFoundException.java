package com.cyberclub.exception;

public class EntityNotFoundException extends ClubException {
    public EntityNotFoundException(String message) {
        super(message, 404);
    }
}
