package com.example.payments.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentIntentResponse {
	private final String id;
	private final long amount;
	private final String currency;
	private final String customerId;
	private final String description;
	private final String status;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final boolean idempotentReplay;
	private final List<PaymentTransactionResponse> transactions;

	public PaymentIntentResponse(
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
		this.id = id;
		this.amount = amount;
		this.currency = currency;
		this.customerId = customerId;
		this.description = description;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.idempotentReplay = idempotentReplay;
		this.transactions = transactions;
	}

	public String getId() {
		return id;
	}

	public long getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

	public String getCustomerId() {
		return customerId;
	}

	public String getDescription() {
		return description;
	}

	public String getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public boolean isIdempotentReplay() {
		return idempotentReplay;
	}

	public List<PaymentTransactionResponse> getTransactions() {
		return transactions;
	}
}
