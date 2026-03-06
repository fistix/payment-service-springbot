package com.example.payments.service;

import com.example.payments.domain.IdempotencyKey;
import com.example.payments.domain.PaymentIntent;
import com.example.payments.domain.PaymentIntentStatus;
import com.example.payments.domain.PaymentTransaction;
import com.example.payments.dto.CreatePaymentIntentRequest;
import com.example.payments.dto.PaymentIntentResponse;
import com.example.payments.dto.PaymentTransactionResponse;
import com.example.payments.exception.NotFoundException;
import com.example.payments.outbox.OutboxService;
import com.example.payments.repository.IdempotencyKeyRepository;
import com.example.payments.repository.PaymentIntentRepository;
import com.example.payments.repository.PaymentTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PaymentService {
	private final PaymentIntentRepository paymentIntentRepository;
	private final PaymentTransactionRepository paymentTransactionRepository;
	private final IdempotencyKeyRepository idempotencyKeyRepository;
	private OutboxService outboxService;

	public PaymentService(
		PaymentIntentRepository paymentIntentRepository,
		PaymentTransactionRepository paymentTransactionRepository,
		IdempotencyKeyRepository idempotencyKeyRepository,
		OutboxService outboxService	
	) {
		this.paymentIntentRepository = paymentIntentRepository;
		this.paymentTransactionRepository = paymentTransactionRepository;
		this.idempotencyKeyRepository = idempotencyKeyRepository;
		this.outboxService = outboxService;
	}

	@Transactional
	public PaymentIntentResponse createIntent(String idempotencyKey, CreatePaymentIntentRequest request) {
		Optional<IdempotencyKey> existingKey = idempotencyKeyRepository.findById(idempotencyKey);
		if (existingKey.isPresent()) {
			PaymentIntent existingIntent = paymentIntentRepository
				.findById(existingKey.get().getPaymentIntentId())
				.orElseThrow(() -> new NotFoundException("Payment intent not found for idempotency key"));
			return toResponse(existingIntent, true, null);
		}

		PaymentIntent intent = new PaymentIntent();
		intent.setAmount(request.amount());
		intent.setCurrency(request.currency());
		intent.setCustomerId(request.customerId());
		intent.setDescription(request.description());
		intent.setStatus(PaymentIntentStatus.REQUIRES_CONFIRMATION);

		PaymentIntent savedIntent = paymentIntentRepository.save(intent);
		outboxService.enqueue(
			"PROCESS_PAYMENT_INTENT",
			"{\"intentId\":\"" + intent.getId() + "\"}"
		  );
		IdempotencyKey key = new IdempotencyKey();
		key.setIdempotencyKey(idempotencyKey);
		key.setPaymentIntentId(savedIntent.getId());
		idempotencyKeyRepository.save(key);

		return toResponse(savedIntent, false, null);
	}

	@Transactional
	public PaymentIntentResponse confirmIntent(String intentId) {
		PaymentIntent intent = paymentIntentRepository.findById(intentId)
			.orElseThrow(() -> new NotFoundException("Payment intent not found"));

		boolean replay = intent.getStatus() == PaymentIntentStatus.CONFIRMED;
		if (!replay) {
			intent.setStatus(PaymentIntentStatus.CONFIRMED);
			paymentIntentRepository.save(intent);
		}

		List<PaymentTransaction> transactions = paymentTransactionRepository
			.findByPaymentIntentIdOrderByCreatedAtAsc(intentId);
		if (!replay && transactions.isEmpty()) {
			PaymentTransaction transaction = new PaymentTransaction();
			transaction.setPaymentIntentId(intentId);
			transaction.setStatus("CONFIRMED");
			paymentTransactionRepository.save(transaction);
			transactions = paymentTransactionRepository.findByPaymentIntentIdOrderByCreatedAtAsc(intentId);
		}

		return toResponse(intent, replay, mapTransactions(transactions));
	}

	@Transactional(readOnly = true)
	public PaymentIntentResponse getIntent(String intentId) {
		PaymentIntent intent = paymentIntentRepository.findById(intentId)
			.orElseThrow(() -> new NotFoundException("Payment intent not found"));
		List<PaymentTransaction> transactions = paymentTransactionRepository
			.findByPaymentIntentIdOrderByCreatedAtAsc(intentId);
		return toResponse(intent, false, mapTransactions(transactions));
	}

	private List<PaymentTransactionResponse> mapTransactions(List<PaymentTransaction> transactions) {
		return transactions.stream()
			.map(tx -> new PaymentTransactionResponse(
				tx.getId(),
				tx.getProvider(),
				tx.getProviderRef(),
				tx.getStatus(),
				tx.getCreatedAt()
			))
			.collect(Collectors.toList());
	}

	private PaymentIntentResponse toResponse(
		PaymentIntent intent,
		boolean idempotentReplay,
		List<PaymentTransactionResponse> transactions
	) {
		return new PaymentIntentResponse(
			intent.getId(),
			intent.getAmount(),
			intent.getCurrency(),
			intent.getCustomerId(),
			intent.getDescription(),
			intent.getStatus().name(),
			intent.getCreatedAt(),
			intent.getUpdatedAt(),
			idempotentReplay,
			transactions
		);
	}
}
