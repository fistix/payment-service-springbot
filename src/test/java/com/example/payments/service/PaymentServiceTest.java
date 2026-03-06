package com.example.payments.service;

import com.example.payments.dto.CreatePaymentIntentRequest;
import com.example.payments.dto.PaymentIntentResponse;
import com.example.payments.repository.IdempotencyKeyRepository;
import com.example.payments.repository.PaymentIntentRepository;
import com.example.payments.repository.PaymentTransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = com.example.payments.PaymentsServiceApplication.class)
@Transactional
class PaymentServiceTest {

	@Autowired
	private PaymentService paymentService;

	@Autowired
	private PaymentIntentRepository paymentIntentRepository;

	@Autowired
	private PaymentTransactionRepository paymentTransactionRepository;

	@Autowired
	private IdempotencyKeyRepository idempotencyKeyRepository;

	@Test
	void createIntentUsesIdempotencyKey() {
		CreatePaymentIntentRequest request = new CreatePaymentIntentRequest(
			1200L,
			"USD",
			"cust_123",
			"Order 99"
		);
		PaymentIntentResponse first = paymentService.createIntent("key-1", request);
		PaymentIntentResponse second = paymentService.createIntent("key-1", request);

		assertThat(first.getId()).isEqualTo(second.getId());
		assertThat(second.isIdempotentReplay()).isTrue();
		assertThat(paymentIntentRepository.count()).isEqualTo(1);
		assertThat(idempotencyKeyRepository.count()).isEqualTo(1);
		assertThat(paymentTransactionRepository.count()).isEqualTo(0);
	}

	@Test
	void confirmIsIdempotent() {
		CreatePaymentIntentRequest request = new CreatePaymentIntentRequest(
			500L,
			"EUR",
			"cust_456",
			null
		);
		PaymentIntentResponse intent = paymentService.createIntent("key-2", request);

		paymentService.confirmIntent(intent.getId());
		paymentService.confirmIntent(intent.getId());

		assertThat(paymentTransactionRepository
			.findByPaymentIntentIdOrderByCreatedAtAsc(intent.getId()))
			.hasSize(1);
	}
}
