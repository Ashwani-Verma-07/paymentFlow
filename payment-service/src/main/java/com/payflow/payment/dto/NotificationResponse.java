package com.payflow.payment.dto;

import com.payflow.payment.entity.Notification;
import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        String title,
        String message,
        String type,
        String paymentId,
        boolean read,
        LocalDateTime createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.getPaymentId(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}