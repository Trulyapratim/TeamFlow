package com.teamflow.migration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.flyway.baseline-on-migrate=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class FlywayMigrationIntegrationTest {

    // Dedicated database, isolated from the other integration tests.
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18-alpine")
                    .withDatabaseName("teamflow_flyway_test")
                    .withUsername("teamflow_test")
                    .withPassword("test-only-password");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void freshDatabaseIsCreatedByFlyway() {

        String version = jdbcTemplate.queryForObject(
                "SELECT version FROM flyway_schema_history WHERE success = true",
                String.class
        );

        String type = jdbcTemplate.queryForObject(
                "SELECT type FROM flyway_schema_history WHERE success = true",
                String.class
        );

        Integer tableCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN (
                      'employees',
                      'project',
                      'employee_project',
                      'user_accounts'
                  )
                """,
                Integer.class
        );

        assertEquals("2", version);
        assertEquals("SQL_BASELINE", type);
        assertEquals(4, tableCount);
    }
}
