package com.example.payments.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "idempotency_key")
public class IdempotencyKey {

	@Id
	@Column(name = "idempotency_key", length = 128, nullable = false)
	private String idempotencyKey;

	@Column(name = "payment_intent_id", length = 36, nullable = false)
	private String paymentIntentId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "payment_intent_id", insertable = false, updatable = false)
	private PaymentIntent paymentIntent;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public void setIdempotencyKey(String idempotencyKey) {
		this.idempotencyKey = idempotencyKey;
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

	public Instant getCreatedAt() {
		return createdAt;
	}
}
