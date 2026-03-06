package com.example.payments.outbox;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payment_outbox")
public class PaymentOutbox {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "event_type", nullable = false, length = 64)
  private String eventType;

  @Column(name = "payload", nullable = false, columnDefinition = "json")
  private String payload; // keep as String for simplicity

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 16)
  private OutboxStatus status = OutboxStatus.PENDING;

  @Column(name = "attempts", nullable = false)
  private int attempts = 0;

  @Column(name = "max_attempts", nullable = false)
  private int maxAttempts = 10;

  @Column(name = "next_run_at", nullable = false)
  private Instant nextRunAt = Instant.now();

  @Column(name = "last_error", columnDefinition = "text")
  private String lastError;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @PreUpdate
  void onUpdate() {
    this.updatedAt = Instant.now();
  }

  // getters/setters omitted for brevity (use Lombok if you prefer)
  // --- minimal getters/setters you will need:

  public Long getId() { return id; }
  public String getEventType() { return eventType; }
  public void setEventType(String eventType) { this.eventType = eventType; }
  public String getPayload() { return payload; }
  public void setPayload(String payload) { this.payload = payload; }
  public OutboxStatus getStatus() { return status; }
  public void setStatus(OutboxStatus status) { this.status = status; }
  public int getAttempts() { return attempts; }
  public void setAttempts(int attempts) { this.attempts = attempts; }
  public int getMaxAttempts() { return maxAttempts; }
  public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
  public Instant getNextRunAt() { return nextRunAt; }
  public void setNextRunAt(Instant nextRunAt) { this.nextRunAt = nextRunAt; }
  public String getLastError() { return lastError; }
  public void setLastError(String lastError) { this.lastError = lastError; }
}