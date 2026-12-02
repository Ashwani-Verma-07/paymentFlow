
package com.payflow.payment.service;

import com.payflow.payment.dto.CreatePaymentRequest;
import com.payflow.payment.dto.PaymentResponse;
import com.payflow.payment.entity.Payment;
import com.payflow.payment.entity.PaymentStatus;
import com.payflow.payment.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public PaymentResponse createPayment(
            String senderUserId,
            String idempotencyKey,
            CreatePaymentRequest request
    ) {
        if (request.sourceWalletId()
                .equals(request.destinationWalletId())) {
            throw new IllegalArgumentException(
                    "Source and destination wallets must be different"
            );
        }

        Payment payment = new Payment();

        payment.setSenderUserId(senderUserId);
        payment.setSourceWalletId(request.sourceWalletId());
        payment.setDestinationWalletId(request.destinationWalletId());
        payment.setAmount(request.amount());
        payment.setCurrency(request.currency());
        payment.setDescription(request.description());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setStatus(PaymentStatus.PENDING);

        Payment savedPayment = paymentRepository.save(payment);

        return PaymentResponse.from(savedPayment);
    }
}
