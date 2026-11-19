
package com.teamflow;

import com.teamflow.testsupport.AbstractPostgresIntegrationTest;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.jpa.open-in-view=false",
		"spring.datasource.hikari.maximum-pool-size=5"
})
class TeamflowBackendApplicationTests
		extends AbstractPostgresIntegrationTest {

	@Test
	void contextLoads() {
	}
}
