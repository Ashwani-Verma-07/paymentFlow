
package com.payflow.payment.controller;

import com.payflow.payment.dto.CreatePaymentRequest;
import com.payflow.payment.dto.PaymentResponse;
import com.payflow.payment.dto.RecipientResponse;
import com.payflow.payment.service.PaymentService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService     paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse createPayment(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request
    ) {
        String senderUserId = jwt.getSubject();
        String accessToken = jwt.getTokenValue();

        return paymentService.createPayment(
                senderUserId,
                idempotencyKey,
                accessToken,
                request
        );
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse getPaymentById(
            @PathVariable String paymentId,
            @AuthenticationPrincipal Jwt jwt) {

        String senderUserId = jwt.getSubject();

        return paymentService.getPaymentById(
                paymentId,
                senderUserId
        );
    }

    @GetMapping("/my-payments")
    public Page<PaymentResponse> getMyPayments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        String senderUserId = jwt.getSubject();

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 100"
            );
        }

        Pageable pageable = PageRequest.of(page, size);

        return paymentService.getMyPayments(senderUserId, pageable);
    }

    @GetMapping("/recipients/lookup")
    public RecipientResponse lookupRecipient(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String email
    ) {
        return paymentService.lookupRecipient(
                email,
                jwt.getSubject()
        );
    }
}
