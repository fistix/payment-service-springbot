package com.example.payments.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class OutboxProcessor {
  private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

  private final OutboxProcessingService service;

  public OutboxProcessor(OutboxProcessingService service) {
    this.service = service;
  }

  @Scheduled(fixedDelayString = "1000")
  public void tick() {
    log.info("OutboxProcessor tick()");
    service.processBatch(20);
  }
}