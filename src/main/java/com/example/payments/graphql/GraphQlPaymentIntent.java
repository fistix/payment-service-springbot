package com.example.payments.graphql;

import com.example.payments.domain.PaymentIntentStatus;

import java.time.OffsetDateTime;
import java.util.List;

public record GraphQlPaymentIntent(
	String id,
	double amount,
	String currency,
	String customerId,
	String description,
	PaymentIntentStatus status,
	OffsetDateTime createdAt,
	OffsetDateTime updatedAt,
	List<GraphQlPaymentTransaction> transactions
) {
}
