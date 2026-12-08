package com.nova.bank.credit_card;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"jwt.secret=test-only-key-for-credit-card-service-tests-123456",
		"spring.datasource.url=jdbc:h2:mem:creditcardtest;DB_CLOSE_DELAY=-1;MODE=MySQL",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"eureka.client.enabled=false"
})
class CreditCardServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
