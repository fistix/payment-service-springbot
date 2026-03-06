package com.example.payments.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
	name = "payment_transaction",
	indexes = {
		@Index(name = "idx_payment_transaction_intent_id", columnList = "payment_intent_id")
	}
)
public class PaymentTransaction {

	@Id
	@Column(length = 36, nullable = false)
	private String id;

	@Column(name = "payment_intent_id", length = 36, nullable = false)
	private String paymentIntentId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "payment_intent_id", insertable = false, updatable = false)
	private PaymentIntent paymentIntent;

	@Column(length = 64, nullable = false)
	private String provider = "SIMULATED";

	@Column(name = "provider_ref", length = 64, nullable = false)
	private String providerRef;

	@Column(length = 32, nullable = false)
	private String status;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		if (id == null) {
			id = UUID.randomUUID().toString();
		}
		if (providerRef == null) {
			providerRef = UUID.randomUUID().toString();
		}
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getPaymentIntentId() {
		return paymentIntentId;
	}

	public void setPaymentIntentId(String paymentIntentId) {
		this.paymentIntentId = paymentIntentId;
	}

	public PaymentIntent getPaymentIntent() {
		return paymentIntent;
	}

	public void setPaymentIntent(PaymentIntent paymentIntent) {
		this.paymentIntent = paymentIntent;
	}

	public String getProvider() {
		return provider;
	}

	public void setProvider(String provider) {
		this.provider = provider;
	}

	public String getProviderRef() {
		return providerRef;
	}

	public void setProviderRef(String providerRef) {
		this.providerRef = providerRef;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
