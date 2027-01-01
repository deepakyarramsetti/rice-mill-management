package com.ricemill.operations.inventory.service;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.test.context.DynamicPropertyRegistry;

public final class LocalMySqlTestDatabase {
    private static final Pattern LOCAL_TEST_URL = Pattern.compile(
        "^jdbc:mysql://(localhost|127\\.0\\.0\\.1)(?::([0-9]{1,5}))?/([A-Za-z0-9_$-]+)(?:\\?([^#]*))?$",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern ROUTING_PROPERTY = Pattern.compile(
        "(?i)^(socketfactory|socketfactoryarg|dnssrv|address|host|loadbalance|replication|"
            + "socksproxyhost|socksproxyport|useconfigs)$");

    private LocalMySqlTestDatabase() {}

    public static void registerProperties(DynamicPropertyRegistry registry, long millId) {
        registry.add("spring.datasource.url", LocalMySqlTestDatabase::url);
        registry.add("spring.datasource.username", () -> required("STOCK_TEST_MYSQL_USERNAME"));
        registry.add("spring.datasource.password", () -> required("STOCK_TEST_MYSQL_PASSWORD"));
        registry.add("ricemill.single-mill-id", () -> Long.toString(millId));
    }

    public static String url() {
        String url = required("STOCK_TEST_MYSQL_URL");
        validateUrl(url);
        return url;
    }

    public static void validateUrl(String url) {
        Matcher matcher = LOCAL_TEST_URL.matcher(url);
        if (!matcher.matches() || !matcher.group(3).toLowerCase(Locale.ROOT).endsWith("_test")) {
            throw new IllegalArgumentException(
                "STOCK_TEST_MYSQL_URL must use localhost or 127.0.0.1 and a database name ending in _test.");
        }
        String port = matcher.group(2);
        if (port != null && (Integer.parseInt(port) < 1 || Integer.parseInt(port) > 65535)) {
            throw new IllegalArgumentException("STOCK_TEST_MYSQL_URL contains an invalid port.");
        }
        String query = matcher.group(4);
        if (query != null) {
            for (String parameter : query.split("&")) {
                String[] nameAndValue = parameter.split("=", 2);
                if (nameAndValue.length > 0 && ROUTING_PROPERTY.matcher(nameAndValue[0]).matches()) {
                    throw new IllegalArgumentException(
                        "STOCK_TEST_MYSQL_URL cannot use a host-routing connection option.");
                }
            }
        }
    }

    static void ensureMill(EntityManager entityManager, long millId, String code, String name) {
        List<?> existing = entityManager.createNativeQuery("select code from mills where id = :millId")
            .setParameter("millId", millId).getResultList();
        if (existing.isEmpty()) {
            entityManager.createNativeQuery("""
                insert into mills (id, code, name, state_code)
                values (:millId, :code, :name, '29')
                """).setParameter("millId", millId).setParameter("code", code)
                .setParameter("name", name).executeUpdate();
            return;
        }
        if (!code.equals(existing.get(0).toString())) {
            throw new IllegalStateException("The reserved local test mill ID is already in use.");
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set to run MySQL integration tests.");
        }
        return value;
    }
}
