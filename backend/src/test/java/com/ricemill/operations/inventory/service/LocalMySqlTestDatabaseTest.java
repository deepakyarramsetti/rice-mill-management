package com.ricemill.operations.inventory.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LocalMySqlTestDatabaseTest {
    @Test
    void acceptsOnlyLocalhostTestDatabaseUrls() {
        assertDoesNotThrow(() ->
            LocalMySqlTestDatabase.validateUrl("jdbc:mysql://localhost:3306/ricemill_test?serverTimezone=UTC"));
        assertDoesNotThrow(() ->
            LocalMySqlTestDatabase.validateUrl("jdbc:mysql://127.0.0.1/ricemill_test"));
    }

    @Test
    void rejectsRemoteHostsAndHostRoutingOptions() {
        assertThrows(IllegalArgumentException.class, () ->
            LocalMySqlTestDatabase.validateUrl("jdbc:mysql://prod.example.rds.amazonaws.com/ricemill_test"));
        assertThrows(IllegalArgumentException.class, () ->
            LocalMySqlTestDatabase.validateUrl("jdbc:mysql://192.168.1.10/ricemill_test"));
        assertThrows(IllegalArgumentException.class, () ->
            LocalMySqlTestDatabase.validateUrl("jdbc:mysql://localhost/ricemill_test?socketFactory=remote"));
        assertThrows(IllegalArgumentException.class, () ->
            LocalMySqlTestDatabase.validateUrl("jdbc:mysql://localhost/ricemill_db"));
    }
}
