package com.example.payments.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface PaymentOutboxRepository extends JpaRepository<PaymentOutbox, Long> {

  @Query(value = """
      SELECT * FROM payment_outbox
      WHERE status = 'PENDING'
        AND next_run_at <= ?1
      ORDER BY id
      LIMIT ?2
      FOR UPDATE SKIP LOCKED
      """, nativeQuery = true)
  List<PaymentOutbox> lockNextPendingJobs(Instant now, int limit);

  @Modifying
  @Query(value = """
      UPDATE payment_outbox
      SET status = 'PENDING', next_run_at = ?2, last_error = ?3, attempts = ?4
      WHERE id = ?1
      """, nativeQuery = true)
  int markRetry(Long id, Instant nextRunAt, String lastError, int attempts);

  @Modifying
  @Query(value = """
      UPDATE payment_outbox
      SET status = 'DONE', last_error = NULL
      WHERE id = ?1
      """, nativeQuery = true)
  int markDone(Long id);

  @Modifying
  @Query(value = """
      UPDATE payment_outbox
      SET status = 'FAILED', last_error = ?2
      WHERE id = ?1
      """, nativeQuery = true)
  int markFailed(Long id, String lastError);

  @Modifying
  @Query(value = """
      UPDATE payment_outbox
      SET status = 'PROCESSING'
      WHERE id = ?1
      """, nativeQuery = true)
  int markProcessing(Long id);
}