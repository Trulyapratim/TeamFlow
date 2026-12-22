package com.teamflow.config;

import com.teamflow.testsupport.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("prod")
class ProductionConfigIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    Environment environment;

    @Test
    void productionProfileUsesSecureSettings() {
        // 1. Verify SQL printing is false
        assertEquals(
                Boolean.FALSE,
                environment.getProperty("spring.jpa.show-sql", Boolean.class)
        );

        // 2. Verify SQL formatting is false
        assertEquals(
                Boolean.FALSE,
                environment.getProperty("spring.jpa.properties.hibernate.format_sql", Boolean.class)
        );

        // 3. Verify secure session cookies are true
        assertEquals(
                Boolean.TRUE,
                environment.getProperty("server.servlet.session.cookie.secure", Boolean.class)
        );
    }
}