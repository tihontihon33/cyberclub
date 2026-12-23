package com.cyberclub.security;

import com.cyberclub.model.User;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AuthSessionManager {
    private final Map<String, User> activeTokens = new ConcurrentHashMap<>();

    public String createSession(User user) {
        String token = UUID.randomUUID().toString();
        activeTokens.put(token, user);
        return token;
    }

    public Optional<User> getUserByToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(activeTokens.get(token));
    }

    public void invalidate(String token) {
        if (token != null) {
            activeTokens.remove(token);
        }
    }
}
