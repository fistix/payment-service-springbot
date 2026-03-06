package com.example.payments.outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class OutboxService {

  private final PaymentOutboxRepository repo;

  public OutboxService(PaymentOutboxRepository repo) {
    this.repo = repo;
  }

  @Transactional
  public PaymentOutbox enqueue(String eventType, String payloadJson) {
    PaymentOutbox job = new PaymentOutbox();
    job.setEventType(eventType);
    job.setPayload(payloadJson);
    job.setStatus(OutboxStatus.PENDING);
    job.setNextRunAt(Instant.now());
    return repo.save(job);
  }
}