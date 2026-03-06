package com.example.payments.outbox;

import org.springframework.stereotype.Service;

@Service
public class ProviderPaymentService {

  public void processPaymentIntent(String payloadJson) {
    // Parse payloadJson -> extract intentId (keep simple first; we can use Jackson later)
    // Then call provider API (Stripe/Adyen) and update DB status

    // For now, just simulate success
    // Later: integrate Resilience4j circuit breaker + retries here.
  }
}