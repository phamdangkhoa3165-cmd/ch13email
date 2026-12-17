package org.example.util;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.example.model.business.User;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Properties;
import java.util.regex.Pattern;

public final class MailUtil {
    private static final Pattern OK_TRUE_PATTERN = Pattern.compile("\"ok\"\\s*:\\s*true");
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private MailUtil() {
    }

    public static void sendWelcomeEmail(User user) throws MessagingException {
        if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
            throw new IllegalStateException("Recipient email must not be empty.");
        }

        String recipient = user.getEmail().trim();
        String scriptUrl = setting("APPS_SCRIPT_URL", "apps.script.url", null);
        if (scriptUrl != null) {
            sendViaAppsScript(user, recipient, scriptUrl);
            return;
        }

        sendViaSmtp(user, recipient);
    }

    private static void sendViaAppsScript(User user, String recipient, String scriptUrl)
            throws MessagingException {
        String scriptSecret = setting("APPS_SCRIPT_SECRET", "apps.script.secret", null);
        if (scriptSecret == null) {
            throw new IllegalStateException(
                    "Set APPS_SCRIPT_SECRET (or apps.script.secret) when APPS_SCRIPT_URL is set.");
        }

        URI uri;
        try {
            uri = URI.create(scriptUrl);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("APPS_SCRIPT_URL is not a valid URL.", exception);
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalStateException("APPS_SCRIPT_URL must start with https://");
        }

        String payload = "{"
                + "\"token\":\"" + escapeJson(scriptSecret) + "\","
                + "\"to\":\"" + escapeJson(recipient) + "\","
                + "\"subject\":\"Welcome to our email list\","
                + "\"body\":\"" + escapeJson(buildBody(user, recipient)) + "\","
                + "\"senderName\":\"Email List Team\""
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            String responseBody = response.body() == null ? "" : response.body();

            if (status < 200 || status >= 300) {
                throw new MessagingException(
                        "Apps Script HTTP " + status + ": " + previewBody(responseBody));
            }
            if (!OK_TRUE_PATTERN.matcher(responseBody).find()) {
                throw new MessagingException(
                        "Apps Script rejected request: " + previewBody(responseBody));
            }
        } catch (IOException exception) {
            throw new MessagingException("Failed to reach Apps Script Web App.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new MessagingException("Apps Script request was interrupted.", exception);
        }
    }

    private static void sendViaSmtp(User user, String recipient) throws MessagingException {
        SmtpConfig config = SmtpConfig.load();
        Properties properties = buildSmtpProperties(config);

        Authenticator authenticator = config.auth()
                ? new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(config.username(), config.password());
            }
        }
                : null;

        Session session = Session.getInstance(properties, authenticator);

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(config.from(), true));
        message.setRecipient(
                Message.RecipientType.TO,
                new InternetAddress(recipient, true)
        );
        message.setSentDate(new Date());
        message.setSubject("Welcome to our email list", StandardCharsets.UTF_8.name());
        message.setText(buildBody(user, recipient), StandardCharsets.UTF_8.name());

        Transport.send(message);
    }

    private static Properties buildSmtpProperties(SmtpConfig config) {
        Properties properties = new Properties();
        properties.put("mail.transport.protocol", "smtp");
        properties.put("mail.smtp.host", config.host());
        properties.put("mail.smtp.port", String.valueOf(config.port()));
        properties.put("mail.smtp.auth", String.valueOf(config.auth()));
        properties.put("mail.smtp.starttls.enable", String.valueOf(config.startTls()));
        properties.put("mail.smtp.starttls.required", String.valueOf(config.startTls()));
        properties.put("mail.smtp.ssl.enable", String.valueOf(config.ssl()));
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");

        if (config.startTls() || config.ssl()) {
            properties.put("mail.smtp.ssl.checkserveridentity", "true");
        }

        return properties;
    }

    private static String buildFullName(User user) {
        String first = safeTrim(user.getFirstName());
        String last = safeTrim(user.getLastName());
        return (first + " " + last).trim();
    }

    private static String buildBody(User user, String recipient) {
        String fullName = buildFullName(user);
        String greeting = fullName.isEmpty() ? "there" : fullName;

        return "Hi " + greeting + ",\n\n"
                + "Thanks for joining our email list.\n"
                + "Your registered email address is: " + recipient + "\n\n"
                + "Best regards,\n"
                + "Email List Team";
    }

    private static String previewBody(String body) {
        String trimmed = body.trim().replaceAll("\\s+", " ");
        if (trimmed.isEmpty()) {
            return "(empty response)";
        }
        return trimmed.length() > 300 ? trimmed.substring(0, 300) + "..." : trimmed;
    }

    private static String escapeJson(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '\\' -> builder.append("\\\\");
                case '"' -> builder.append("\\\"");
                case '\b' -> builder.append("\\b");
                case '\f' -> builder.append("\\f");
                case '\n' -> builder.append("\\n");
                case '\r' -> builder.append("\\r");
                case '\t' -> builder.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        builder.append(String.format("\\u%04x", (int) ch));
                    } else {
                        builder.append(ch);
                    }
                }
            }
        }
        return builder.toString();
    }

    private static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String setting(String envName, String propName, String fallback) {
        String value = System.getProperty(propName);
        if (value == null || value.isBlank()) {
            value = System.getenv(envName);
        }
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static boolean parseBoolean(String value, String name) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalStateException(name + " must be 'true' or 'false'.");
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65535) {
                throw new IllegalStateException("SMTP_PORT must be between 1 and 65535.");
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("SMTP_PORT must be a valid integer.", exception);
        }
    }

    private record SmtpConfig(
            String host,
            int port,
            boolean auth,
            boolean startTls,
            boolean ssl,
            String username,
            String password,
            String from
    ) {
        static SmtpConfig load() {
            String host = setting("SMTP_HOST", "smtp.host", null);
            if (host == null) {
                throw new IllegalStateException("SMTP_HOST (or smtp.host) is not set.");
            }

            boolean auth = parseBoolean(setting("SMTP_AUTH", "smtp.auth", "false"), "SMTP_AUTH");
            boolean startTls = parseBoolean(setting("SMTP_STARTTLS", "smtp.starttls", "false"), "SMTP_STARTTLS");
            boolean ssl = parseBoolean(setting("SMTP_SSL", "smtp.ssl", "false"), "SMTP_SSL");

            if (startTls && ssl) {
                throw new IllegalStateException("Enable either SMTP_STARTTLS or SMTP_SSL, not both.");
            }

            String defaultPort = ssl ? "465" : (startTls ? "587" : "25");
            int port = parsePort(setting("SMTP_PORT", "smtp.port", defaultPort));

            String username = setting("SMTP_USERNAME", "smtp.username", null);
            String password = setting("SMTP_PASSWORD", "smtp.password", null);
            if (auth && (username == null || password == null)) {
                throw new IllegalStateException(
                        "Set SMTP_USERNAME and SMTP_PASSWORD when SMTP_AUTH is true.");
            }

            String from = setting("SMTP_FROM", "smtp.from", username);
            if (from == null) {
                throw new IllegalStateException(
                        "Set SMTP_FROM (or SMTP_USERNAME when using authentication).");
            }

            return new SmtpConfig(host, port, auth, startTls, ssl, username, password, from);
        }
    }
}