package com.example.payments;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(classes = PaymentsServiceApplication.class)
@ActiveProfiles("test")
class PaymentsServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
