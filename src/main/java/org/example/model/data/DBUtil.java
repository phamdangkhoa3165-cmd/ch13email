package org.example.model.data;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class DBUtil {
    private static EntityManagerFactory emFactory;

    private DBUtil() {
    }

    public static synchronized EntityManagerFactory getEmFactory() {
        if (emFactory == null) {
            emFactory = createEntityManagerFactory();
        }
        return emFactory;
    }

    public static synchronized void close() {
        if (emFactory != null) {
            emFactory.close();
            emFactory = null;
        }
    }

    private static EntityManagerFactory createEntityManagerFactory() {
        String url = setting("DB_URL", "db.url", null);
        String username = setting("DB_USER", "db.user", null);
        String password = setting("DB_PASSWORD", "db.password", null);

        if (url != null && (username == null || password == null)) {
            String query = URI.create(url.replaceFirst("^jdbc:", "")).getQuery();
            if (query != null) {
                for (String param : query.split("&")) {
                    String[] pair = param.split("=", 2);
                    if (pair.length == 2) {
                        String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
                        String val = URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
                        if ("user".equals(key) && username == null) {
                            username = val;
                        } else if ("password".equals(key) && password == null) {
                            password = val;
                        }
                    }
                }
            }
        }

        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Set DB_PASSWORD (or include password in DB_URL) or db.password system property.");
        }

        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.password", password);

        if (url != null) {
            properties.put("jakarta.persistence.jdbc.url", url);
        }
        if (username != null) {
            properties.put("jakarta.persistence.jdbc.user", username);
        }

        return Persistence.createEntityManagerFactory("emailListPU", properties);
    }

    private static String setting(String environmentName, String propertyName, String fallback) {
        String value = System.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentName);
        }
        return value == null || value.isBlank() ? fallback : value;
    }
}