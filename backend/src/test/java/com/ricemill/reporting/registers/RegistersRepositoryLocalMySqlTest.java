package com.ricemill.reporting.registers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ricemill.operations.inventory.service.LocalMySqlTestDatabase;
import com.ricemill.reporting.registers.dto.RegisterFilters;
import com.ricemill.reporting.registers.dto.RegisterType;
import com.ricemill.reporting.registers.repository.RegistersRepository;
import java.util.Arrays;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@JdbcTest(properties = "spring.flyway.enabled=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(RegistersRepository.class)
class RegistersRepositoryLocalMySqlTest {
    private static final long MILL_ID = 97L;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        LocalMySqlTestDatabase.registerProperties(registry, MILL_ID);
    }

    @Autowired
    private RegistersRepository repository;

    @Test
    void allRegisterQueriesRunAgainstTheLocalSchema() {
        RegisterFilters filters = new RegisterFilters(
            LocalDate.of(2024, 4, 1), LocalDate.of(2025, 3, 31), 701L, 702L, 703L, 0, 25);

        Arrays.stream(RegisterType.values()).forEach(type -> {
            assertEquals(0, repository.findRows(MILL_ID, type, filters, false).size(), type.name());
            assertEquals(0, repository.count(MILL_ID, type, filters), type.name());
            assertEquals(0, repository.totals(MILL_ID, type, filters).records(), type.name());
            repository.options(MILL_ID, type);
        });
    }
}
