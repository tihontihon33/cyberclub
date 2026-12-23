package com.cyberclub.service;

import com.cyberclub.dao.UserDao;
import com.cyberclub.exception.AuthenticationException;
import com.cyberclub.exception.ValidationException;
import com.cyberclub.model.Role;
import com.cyberclub.model.User;
import com.cyberclub.security.AuthSessionManager;
import com.cyberclub.security.PasswordHasher;

public class AuthService {
    private final UserDao userDao;
    private final PasswordHasher passwordHasher;
    private final AuthSessionManager sessionManager;

    public AuthService(UserDao userDao, PasswordHasher passwordHasher, AuthSessionManager sessionManager) {
        this.userDao = userDao;
        this.passwordHasher = passwordHasher;
        this.sessionManager = sessionManager;
    }

    public LoginResult login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ValidationException("Введите логин и пароль");
        }
        User user = userDao.findByUsername(username.trim())
                .orElseThrow(() -> new AuthenticationException("Неверный логин или пароль", 401));
        if (!passwordHasher.verifyPassword(password, user.getPasswordSalt(), user.getPasswordHash())) {
            throw new AuthenticationException("Неверный логин или пароль", 401);
        }
        String token = sessionManager.createSession(user);
        return new LoginResult(token, user.getUsername(), user.getRole());
    }

    public void logout(String token) {
        sessionManager.invalidate(token);
    }

    public User requireAuthenticated(String token) {
        return sessionManager.getUserByToken(token)
                .orElseThrow(() -> new AuthenticationException("Требуется авторизация", 401));
    }

    public User requireAdmin(String token) {
        User user = requireAuthenticated(token);
        if (user.getRole() != Role.ADMIN) {
            throw new AuthenticationException("Недостаточно прав: требуется роль ADMIN", 403);
        }
        return user;
    }

    public record LoginResult(String token, String username, Role role) {}
}
