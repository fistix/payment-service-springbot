package com.example.payments.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class OutboxProcessingService {
  private static final Logger log = LoggerFactory.getLogger(OutboxProcessingService.class);

  private final PaymentOutboxRepository outboxRepo;
  private final ProviderPaymentService providerPaymentService;

  public OutboxProcessingService(PaymentOutboxRepository outboxRepo,
                                 ProviderPaymentService providerPaymentService) {
    this.outboxRepo = outboxRepo;
    this.providerPaymentService = providerPaymentService;
  }

  @Transactional
  public int processBatch(int batchSize) {
    Instant now = Instant.now();

    List<PaymentOutbox> jobs = outboxRepo.lockNextPendingJobs(now, batchSize);
    if (jobs.isEmpty()) {
      log.debug("Outbox: no jobs to process");
      return 0;
    }

    for (PaymentOutbox job : jobs) {
      outboxRepo.markProcessing(job.getId());

      try {
        if ("PROCESS_PAYMENT_INTENT".equals(job.getEventType())) {
          providerPaymentService.processPaymentIntent(job.getPayload());
        } else {
          throw new IllegalArgumentException("Unknown eventType: " + job.getEventType());
        }

        outboxRepo.markDone(job.getId());
        log.info("Outbox job DONE id={} type={}", job.getId(), job.getEventType());

      } catch (Exception e) {
        int attempts = job.getAttempts() + 1;
        String err = e.getClass().getSimpleName() + ": " + (e.getMessage() == null ? "" : e.getMessage());

        if (attempts >= job.getMaxAttempts()) {
          outboxRepo.markFailed(job.getId(), err);
          log.error("Outbox job FAILED id={} type={} attempts={}", job.getId(), job.getEventType(), attempts, e);
        } else {
          Instant nextRun = now.plus(backoff(attempts));
          outboxRepo.markRetry(job.getId(), nextRun, err, attempts);
          log.warn("Outbox job RETRY id={} type={} attempts={} nextRun={}", job.getId(), job.getEventType(), attempts, nextRun);
        }
      }
    }

    return jobs.size();
  }

  private Duration backoff(int attempts) {
    long seconds = Math.min(60, (long) Math.pow(2, Math.min(attempts, 6)));
    return Duration.ofSeconds(seconds);
  }
}