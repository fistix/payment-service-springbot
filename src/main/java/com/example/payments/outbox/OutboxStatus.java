package com.example.payments.outbox;

public enum OutboxStatus {
  PENDING,
  PROCESSING,
  DONE,
  FAILED
}