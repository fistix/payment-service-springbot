package com.example.payments.dto;

import java.time.Instant;
import java.util.List;

public class ConfirmPaymentResponse extends PaymentIntentResponse {
	public ConfirmPaymentResponse(
		String id,
		long amount,
		String currency,
		String customerId,
		String description,
		String status,
		Instant createdAt,
		Instant updatedAt,
		boolean idempotentReplay,
		List<PaymentTransactionResponse> transactions
	) {
		super(id, amount, currency, customerId, description, status, createdAt, updatedAt, idempotentReplay, transactions);
	}
}
