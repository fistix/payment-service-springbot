package com.example.payments.repository;

import com.example.payments.domain.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, String> {
	List<PaymentTransaction> findByPaymentIntentIdOrderByCreatedAtAsc(String paymentIntentId);
}
