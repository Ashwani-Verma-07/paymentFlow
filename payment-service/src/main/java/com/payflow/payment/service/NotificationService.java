package com.payflow.payment.service;

import com.payflow.payment.dto.NotificationResponse;
import com.payflow.payment.entity.Notification;
import com.payflow.payment.entity.Payment;
import com.payflow.payment.entity.PaymentStatus;
import com.payflow.payment.repository.NotificationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void syncPaymentNotification(Payment payment) {

        PaymentStatus status = payment.getStatus();

        if (status == PaymentStatus.PROCESSING) {
            return;
        }

        String title;
        String message;
        String type;

        switch (status) {
            case COMPLETED -> {
                title = "Payment Successful";
                message = "Your payment of " + payment.getCurrency() + " "
                        + payment.getAmount() + " was completed successfully.";
                type = "SUCCESS";
            }
            case FAILED -> {
                title = "Payment Failed";
                message = "Your payment of " + payment.getCurrency() + " "
                        + payment.getAmount() + " could not be completed. Please try again.";
                type = "FAILED";
            }
            case PENDING -> {
                title = "Payment Pending";
                message = "Your payment of " + payment.getCurrency() + " "
                        + payment.getAmount() + " is awaiting confirmation.";
                type = "PENDING";
            }
            default -> {
                return;
            }
        }

        Notification notification = notificationRepository
                .findByUserIdAndPaymentId(
                        payment.getSenderUserId(),
                        payment.getId()
                )
                .orElseGet(Notification::new);

        notification.setUserId(payment.getSenderUserId());
        notification.setPaymentId(payment.getId());
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);

        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotifications(String userId) {
        return notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long id, String userId) {
        Notification notification = notificationRepository
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        notification.setRead(true);
    }

    @Transactional
    public void markAllAsRead(String userId) {
        notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .forEach(notification -> notification.setRead(true));
    }

    @Transactional
    public void deleteNotification(Long id, String userId) {
        if (notificationRepository.findByIdAndUserId(id, userId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Notification not found"
            );
        }

        notificationRepository.deleteByIdAndUserId(id, userId);
    }

    @Transactional
    public void clearAll(String userId) {
        notificationRepository.deleteByUserId(userId);
    }
}