package com.cyberclub.web;

import com.cyberclub.exception.ClubException;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HttpHelper {
    private static final Logger LOGGER = Logger.getLogger(HttpHelper.class.getName());
    private final Gson gson;

    public HttpHelper(Gson gson) {
        this.gson = gson;
    }

    public <T> T readJson(HttpExchange exchange, Class<T> clazz) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            String body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return gson.fromJson(body, clazz);
        }
    }

    public void sendJson(HttpExchange exchange, int statusCode, Object payload) throws IOException {
        byte[] bytes = gson.toJson(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    public void handleException(HttpExchange exchange, Exception e) throws IOException {
        if (e instanceof ClubException ce) {
            sendJson(exchange, ce.getHttpStatus(), Map.of("error", ce.getMessage()));
        } else {
            LOGGER.log(Level.SEVERE, "Ошибка обработки запроса", e);
            sendJson(exchange, 500, Map.of("error", "Ошибка сервера: " + e.getMessage()));
        }
    }

    public String extractToken(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return null;
    }

    public Map<String, String> parseQueryParams(HttpExchange exchange) {
        Map<String, String> result = new HashMap<>();
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null || query.isBlank()) {
            return result;
        }
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String val = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            result.put(key, val);
        }
        return result;
    }
}
