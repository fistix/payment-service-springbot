package com.example.payments.dto;

import java.time.Instant;

public class PaymentTransactionResponse {
	private final String id;
	private final String provider;
	private final String providerRef;
	private final String status;
	private final Instant createdAt;

	public PaymentTransactionResponse(String id, String provider, String providerRef, String status, Instant createdAt) {
		this.id = id;
		this.provider = provider;
		this.providerRef = providerRef;
		this.status = status;
		this.createdAt = createdAt;
	}

	public String getId() {
		return id;
	}

	public String getProvider() {
		return provider;
	}

	public String getProviderRef() {
		return providerRef;
	}

	public String getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
