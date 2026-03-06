package com.example.payments.graphql;

import java.time.OffsetDateTime;

public record GraphQlPaymentTransaction(
	String id,
	String provider,
	String providerRef,
	String status,
	OffsetDateTime createdAt
) {
}
