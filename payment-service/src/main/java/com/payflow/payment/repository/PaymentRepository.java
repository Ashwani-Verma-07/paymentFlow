package com.payflow.payment.repository;

import com.payflow.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    Optional<Payment> findBySenderUserIdAndIdempotencyKey(
            String senderUserId,
            String idempotencyKey
    );
}
