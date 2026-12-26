package com.payflow.payment.repository;

import com.payflow.payment.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdOrderByCreatedAtDesc(String userId);

    Optional<Notification> findByIdAndUserId(Long id, String userId);

    Optional<Notification> findByUserIdAndPaymentId(
            String userId,
            String paymentId
    );

    long countByUserIdAndReadFalse(String userId);

    void deleteByIdAndUserId(Long id, String userId);

    void deleteByUserId(String userId);
}