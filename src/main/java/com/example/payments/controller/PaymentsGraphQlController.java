package com.example.payments.controller;

import com.example.payments.domain.PaymentIntentStatus;
import com.example.payments.dto.CreatePaymentIntentRequest;
import com.example.payments.dto.PaymentIntentResponse;
import com.example.payments.dto.PaymentTransactionResponse;
import com.example.payments.graphql.GraphQlPaymentIntent;
import com.example.payments.graphql.GraphQlPaymentTransaction;
import com.example.payments.service.PaymentService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class PaymentsGraphQlController {

  private final PaymentService paymentService;

  public PaymentsGraphQlController(PaymentService paymentService) {
    this.paymentService = paymentService;
  }

  @QueryMapping
  public GraphQlPaymentIntent paymentIntent(@Argument("id") String id) {
    return toGraphQl(paymentService.getIntent(id));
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
      "intent", toGraphQl(res),
      "idempotentReplay", res.isIdempotentReplay()
    );
  }

  @MutationMapping
  public GraphQlPaymentIntent confirmPaymentIntent(@Argument("id") String id) {
    return toGraphQl(paymentService.confirmIntent(id));
  }

  private GraphQlPaymentIntent toGraphQl(PaymentIntentResponse response) {
    List<PaymentTransactionResponse> transactions = response.getTransactions();
    if (transactions == null) {
      transactions = Collections.emptyList();
    }
    return new GraphQlPaymentIntent(
      response.getId(),
      (double) response.getAmount(),
      response.getCurrency(),
      response.getCustomerId(),
      response.getDescription(),
      PaymentIntentStatus.valueOf(response.getStatus()),
      toOffsetDateTime(response.getCreatedAt()),
      toOffsetDateTime(response.getUpdatedAt()),
      mapTransactions(transactions)
    );
  }

  private List<GraphQlPaymentTransaction> mapTransactions(List<PaymentTransactionResponse> transactions) {
    return transactions.stream()
      .map(tx -> new GraphQlPaymentTransaction(
        tx.getId(),
        tx.getProvider(),
        tx.getProviderRef(),
        tx.getStatus(),
        toOffsetDateTime(tx.getCreatedAt())
      ))
      .collect(Collectors.toList());
  }

  private OffsetDateTime toOffsetDateTime(java.time.Instant instant) {
    if (instant == null) {
      return null;
    }
    return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
  }
}