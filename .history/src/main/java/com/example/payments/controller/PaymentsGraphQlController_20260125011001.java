package com.example.payments.controller;

import com.example.payments.dto.CreatePaymentIntentRequest;
import com.example.payments.dto.PaymentIntentResponse;
import com.example.payments.service.PaymentService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
public class PaymentsGraphQlController {

  private final PaymentService paymentService;

  public PaymentsGraphQlController(PaymentService paymentService) {
    this.paymentService = paymentService;
  }

  @QueryMapping
  public PaymentIntentResponse paymentIntent(@Argument String id) {
    return paymentService.getIntent(id);
  }

  @MutationMapping
  public Map<String, Object> createPaymentIntent(@Argument("input") Map<String, Object> input) {
    // Map->DTO (keep it simple, we can strongly-type later)
    var req = new CreatePaymentIntentRequest(
      ((Number) input.get("amount")).longValue(),
      (String) input.get("currency"),
      (String) input.get("customerId"),
      (String) input.get("description")
    );

    String idempotencyKey = (String) input.get("idempotencyKey");
    var res = paymentService.createIntent(idempotencyKey, req);

    return Map.of(
      "intent", res,
      "idempotentReplay", res.res.getIdempotentReplay() // adjust if your DTO uses getter/field
    );
  }

  @MutationMapping
  public PaymentIntentResponse confirmPaymentIntent(@Argument String id) {
    return paymentService.confirmIntent(id);
  }
}