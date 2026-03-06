package com.example.payments.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreatePaymentIntentRequest(
	@NotNull
	@Positive
	Long amount,
	@NotBlank
	@Size(min = 3, max = 10)
	String currency,
	@NotBlank
	String customerId,
	@Size(max = 1024)
	String description
) {
}
