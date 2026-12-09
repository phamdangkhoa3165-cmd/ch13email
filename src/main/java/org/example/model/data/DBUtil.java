package org.example.model.data;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

public final class DBUtil {
    private static volatile EntityManagerFactory emFactory;

    private DBUtil() {
    }

    public static EntityManagerFactory getEmFactory() {
        EntityManagerFactory current = emFactory;
        if (current == null) {
            synchronized (DBUtil.class) {
                current = emFactory;
                if (current == null) {
                    emFactory = current = createEntityManagerFactory();
                }
            }
        }
        return current;
    }

    public static void close() {
        EntityManagerFactory current = emFactory;
        if (current != null) {
            current.close();
            emFactory = null;
        }
    }

    private static EntityManagerFactory createEntityManagerFactory() {
        String password = setting("DB_PASSWORD", "db.password", null);
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Set the DB_PASSWORD environment variable or db.password system property.");
        }

        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        properties.put("jakarta.persistence.jdbc.url", setting("DB_URL", "db.url",
                "jdbc:postgresql://localhost:5432/murach"));
        properties.put("jakarta.persistence.jdbc.user", setting("DB_USER", "db.user",
                "postgres"));
        properties.put("jakarta.persistence.jdbc.password", password);
        properties.put("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
        properties.put("hibernate.hbm2ddl.auto", "validate");
        properties.put("hibernate.hikari.maximumPoolSize", "10");
        properties.put("hibernate.hikari.poolName", "ch13email-postgres");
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
