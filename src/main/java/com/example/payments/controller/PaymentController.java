package com.example.payments.controller;

import com.example.payments.dto.CreatePaymentIntentRequest;
import com.example.payments.dto.PaymentIntentResponse;
import com.example.payments.service.PaymentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/v1/payments")
public class PaymentController {
	private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@PostMapping("/intents")
	public ResponseEntity<PaymentIntentResponse> createIntent(
		@RequestHeader("Idempotency-Key") String idempotencyKey,
		@Valid @RequestBody CreatePaymentIntentRequest request
	) {
		PaymentIntentResponse response = paymentService.createIntent(idempotencyKey, request);
		if (response.isIdempotentReplay()) {
			return ResponseEntity.ok(response);
		}
		URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
			.path("/{id}")
			.buildAndExpand(response.getId())
			.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PostMapping("/{id}/confirm")
	public ResponseEntity<PaymentIntentResponse> confirmIntent(@PathVariable("id") String id) {
		return ResponseEntity.ok(paymentService.confirmIntent(id));
	}

	@GetMapping("/{id}")
	public ResponseEntity<PaymentIntentResponse> getIntent(@PathVariable("id") String id) {
		return ResponseEntity.ok(paymentService.getIntent(id));
	}

	@PostMapping("/webhooks/provider")
	public ResponseEntity<Void> providerWebhook(@RequestBody(required = false) Object payload) {
		log.info("Received provider webhook payload={}", payload);
		return ResponseEntity.ok().build();
	}
}
