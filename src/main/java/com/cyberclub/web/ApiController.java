package com.cyberclub.web;

import com.cyberclub.exception.ValidationException;
import com.cyberclub.model.PaymentStatus;
import com.cyberclub.model.User;
import com.cyberclub.model.WorkstationStatus;
import com.cyberclub.service.AuthService;
import com.cyberclub.service.GamingSessionService;
import com.cyberclub.service.GamingZoneService;
import com.cyberclub.service.TariffService;
import com.cyberclub.service.WorkstationService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public class ApiController implements HttpHandler {
    private final AuthService authService;
    private final GamingZoneService zoneService;
    private final TariffService tariffService;
    private final WorkstationService workstationService;
    private final GamingSessionService sessionService;
    private final HttpHelper http;

    public ApiController(AuthService authService,
                         GamingZoneService zoneService,
                         TariffService tariffService,
                         WorkstationService workstationService,
                         GamingSessionService sessionService,
                         HttpHelper http) {
        this.authService = authService;
        this.zoneService = zoneService;
        this.tariffService = tariffService;
        this.workstationService = workstationService;
        this.sessionService = sessionService;
        this.http = http;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if (path.equals("/api/auth/login") && method.equals("POST")) {
                LoginRequest req = http.readJson(exchange, LoginRequest.class);
                http.sendJson(exchange, 200, authService.login(req.username(), req.password()));
                return;
            }
            if (path.equals("/api/auth/logout") && method.equals("POST")) {
                authService.logout(http.extractToken(exchange));
                http.sendJson(exchange, 200, Map.of("status", "ok"));
                return;
            }
            if (path.equals("/api/auth/me") && method.equals("GET")) {
                User user = authService.requireAuthenticated(http.extractToken(exchange));
                http.sendJson(exchange, 200, Map.of("username", user.getUsername(), "role", user.getRole()));
                return;
            }

            if (path.startsWith("/api/zones")) {
                handleZones(exchange, method, path);
            } else if (path.startsWith("/api/tariffs")) {
                handleTariffs(exchange, method, path);
            } else if (path.startsWith("/api/workstations")) {
                handleWorkstations(exchange, method, path);
            } else if (path.startsWith("/api/sessions")) {
                handleSessions(exchange, method, path);
            } else {
                http.sendJson(exchange, 404, Map.of("error", "Маршрут не найден"));
            }
        } catch (Exception e) {
            http.handleException(exchange, e);
        }
    }

    private void handleZones(HttpExchange exchange, String method, String path) throws IOException {
        String token = http.extractToken(exchange);
        if (path.equals("/api/zones") && method.equals("GET")) {
            authService.requireAuthenticated(token);
            http.sendJson(exchange, 200, zoneService.getAll());
        } else if (path.equals("/api/zones") && method.equals("POST")) {
            authService.requireAdmin(token);
            ZoneRequest req = http.readJson(exchange, ZoneRequest.class);
            http.sendJson(exchange, 201, zoneService.create(req.name(), req.description()));
        } else if (path.matches("/api/zones/\\d+") && method.equals("PUT")) {
            authService.requireAdmin(token);
            ZoneRequest req = http.readJson(exchange, ZoneRequest.class);
            http.sendJson(exchange, 200, zoneService.update(parseLastId(path), req.name(), req.description()));
        } else if (path.matches("/api/zones/\\d+") && method.equals("DELETE")) {
            authService.requireAdmin(token);
            Long id = parseLastId(path);
            zoneService.delete(id);
            http.sendJson(exchange, 200, Map.of("deleted", id));
        } else {
            http.sendJson(exchange, 405, Map.of("error", "Метод не поддерживается"));
        }
    }

    private void handleTariffs(HttpExchange exchange, String method, String path) throws IOException {
        String token = http.extractToken(exchange);
        if (path.equals("/api/tariffs") && method.equals("GET")) {
            authService.requireAuthenticated(token);
            http.sendJson(exchange, 200, tariffService.getAll());
        } else if (path.equals("/api/tariffs") && method.equals("POST")) {
            authService.requireAdmin(token);
            TariffRequest req = http.readJson(exchange, TariffRequest.class);
            http.sendJson(exchange, 201, tariffService.create(req.name(), req.hourlyRate(), req.description()));
        } else if (path.matches("/api/tariffs/\\d+") && method.equals("PUT")) {
            authService.requireAdmin(token);
            TariffRequest req = http.readJson(exchange, TariffRequest.class);
            http.sendJson(exchange, 200, tariffService.update(parseLastId(path), req.name(), req.hourlyRate(), req.description()));
        } else if (path.matches("/api/tariffs/\\d+") && method.equals("DELETE")) {
            authService.requireAdmin(token);
            Long id = parseLastId(path);
            tariffService.delete(id);
            http.sendJson(exchange, 200, Map.of("deleted", id));
        } else {
            http.sendJson(exchange, 405, Map.of("error", "Метод не поддерживается"));
        }
    }

    private void handleWorkstations(HttpExchange exchange, String method, String path) throws IOException {
        String token = http.extractToken(exchange);
        if (path.equals("/api/workstations") && method.equals("GET")) {
            authService.requireAuthenticated(token);
            Map<String, String> q = http.parseQueryParams(exchange);
            Long zoneId = parseLongOrNull(q.get("zoneId"));
            WorkstationStatus status = parseEnumOrNull(WorkstationStatus.class, q.get("status"));
            http.sendJson(exchange, 200, workstationService.getFiltered(zoneId, status, q.get("search")));
        } else if (path.equals("/api/workstations") && method.equals("POST")) {
            authService.requireAdmin(token);
            WorkstationRequest req = http.readJson(exchange, WorkstationRequest.class);
            http.sendJson(exchange, 201, workstationService.create(req.zoneId(), req.seatNumber(), req.specs()));
        } else if (path.matches("/api/workstations/\\d+") && method.equals("PUT")) {
            authService.requireAdmin(token);
            WorkstationRequest req = http.readJson(exchange, WorkstationRequest.class);
            WorkstationStatus status = parseEnumOrNull(WorkstationStatus.class, req.status());
            http.sendJson(exchange, 200, workstationService.update(parseLastId(path), req.zoneId(), req.seatNumber(), req.specs(), status));
        } else if (path.matches("/api/workstations/\\d+") && method.equals("DELETE")) {
            authService.requireAdmin(token);
            Long id = parseLastId(path);
            workstationService.delete(id);
            http.sendJson(exchange, 200, Map.of("deleted", id));
        } else {
            http.sendJson(exchange, 405, Map.of("error", "Метод не поддерживается"));
        }
    }

    private void handleSessions(HttpExchange exchange, String method, String path) throws IOException {
        String token = http.extractToken(exchange);
        authService.requireAuthenticated(token);

        if (path.equals("/api/sessions") && method.equals("GET")) {
            Map<String, String> q = http.parseQueryParams(exchange);
            Long zoneId = parseLongOrNull(q.get("zoneId"));
            Long tariffId = parseLongOrNull(q.get("tariffId"));
            PaymentStatus paymentStatus = parseEnumOrNull(PaymentStatus.class, q.get("paymentStatus"));
            http.sendJson(exchange, 200,
                    sessionService.getFiltered(q.get("search"), zoneId, tariffId, paymentStatus, q.get("sortBy")));
        } else if (path.equals("/api/sessions") && method.equals("POST")) {
            CreateSessionRequest req = http.readJson(exchange, CreateSessionRequest.class);
            PaymentStatus status = parseEnumOrNull(PaymentStatus.class, req.paymentStatus());
            http.sendJson(exchange, 201, sessionService.create(
                    req.workstationId(), req.tariffId(), req.clientName(),
                    req.startTime(), req.endTime(), status
            ));
        } else if (path.matches("/api/sessions/\\d+") && method.equals("PUT")) {
            UpdateSessionRequest req = http.readJson(exchange, UpdateSessionRequest.class);
            PaymentStatus status = parseEnumOrNull(PaymentStatus.class, req.paymentStatus());
            http.sendJson(exchange, 200, sessionService.update(
                    parseLastId(path), req.clientName(), req.endTime(), status
            ));
        } else if (path.matches("/api/sessions/\\d+") && method.equals("DELETE")) {
            Long id = parseLastId(path);
            sessionService.delete(id);
            http.sendJson(exchange, 200, Map.of("deleted", id));
        } else {
            http.sendJson(exchange, 405, Map.of("error", "Метод не поддерживается"));
        }
    }

    private Long parseLastId(String path) {
        String[] parts = path.split("/");
        return Long.parseLong(parts[parts.length - 1]);
    }

    private Long parseLongOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new ValidationException("Некорректный числовой параметр: " + value);
        }
    }

    private <E extends Enum<E>> E parseEnumOrNull(Class<E> enumClass, String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Enum.valueOf(enumClass, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Некорректное значение статуса: " + value);
        }
    }

    private record LoginRequest(String username, String password) {}
    private record ZoneRequest(String name, String description) {}
    private record TariffRequest(String name, BigDecimal hourlyRate, String description) {}
    private record WorkstationRequest(Long zoneId, String seatNumber, String specs, String status) {}
    private record CreateSessionRequest(Long workstationId, Long tariffId, String clientName,
                                        LocalDateTime startTime, LocalDateTime endTime, String paymentStatus) {}
    private record UpdateSessionRequest(String clientName, LocalDateTime endTime, String paymentStatus) {}
}
