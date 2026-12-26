package com.payflow.payment.service;

import com.payflow.payment.dto.CreatePaymentRequest;
import com.payflow.payment.dto.PaymentResponse;
import com.payflow.payment.entity.Payment;
import com.payflow.payment.entity.PaymentStatus;
import com.payflow.payment.repository.PaymentRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import com.payflow.payment.service.NotificationService;
import com.payflow.payment.dto.RecipientResponse;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RestClient restClient;
    private final String walletServiceBaseUrl;
    private final String internalServiceKey;
    private final NotificationService notificationService;
    private final String authServiceBaseUrl;

    private record InternalUserResponse(
            String userId,
            String fullName,
            String email,
            String role,
            String status
    ) {}

    private record RecipientWallet(
            String walletId,
            String walletNumber,
            String walletType,
            String currency,
            String status
    ) {}

    public PaymentService(
            PaymentRepository paymentRepository,
            NotificationService notificationService,
            RestClient.Builder restClientBuilder,
            @Value("${wallet.service.base-url}") String walletServiceBaseUrl,
            @Value("${auth.service.base-url}") String authServiceBaseUrl,
            @Value("${payflow.internal-service-key}") String internalServiceKey

    ) {
        this.paymentRepository = paymentRepository;
        this.notificationService = notificationService;
        this.restClient = restClientBuilder.build();
        this.walletServiceBaseUrl = walletServiceBaseUrl;
        this.authServiceBaseUrl = authServiceBaseUrl;
        this.internalServiceKey = internalServiceKey;
    }
    public PaymentResponse createPayment(
            String senderUserId,
            String idempotencyKey,
            String accessToken,
            CreatePaymentRequest request
    ) {

        // Validate idempotency key.
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key header is required"
            );
        }

        idempotencyKey = idempotencyKey.trim();

        if (idempotencyKey.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must not exceed 100 characters"
            );
        }

        // Validate source and destination wallets.
        if (request.sourceWalletId().equals(request.destinationWalletId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source and destination wallets must be different"
            );
        }

        // Check whether this user has already used this key.
        var existingPayment =
                paymentRepository.findBySenderUserIdAndIdempotencyKey(
                        senderUserId,
                        idempotencyKey
                );

        Payment payment;

        if (existingPayment.isPresent()) {

            payment = existingPayment.get();

            boolean sameRequest =
                    payment.getSourceWalletId().equals(request.sourceWalletId())
                            && payment.getDestinationWalletId().equals(request.destinationWalletId())
                            && payment.getAmount().compareTo(request.amount()) == 0
                            && payment.getCurrency().equals(request.currency())
                            && Objects.equals(payment.getDescription(), request.description());

            if (!sameRequest) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key was already used with different payment details"
                );
            }

            // Do not process a payment that has already finished.
            if (payment.getStatus() == PaymentStatus.COMPLETED
                    || payment.getStatus() == PaymentStatus.FAILED
                    || payment.getStatus() == PaymentStatus.REVERSED) {
                return PaymentResponse.from(payment);
            }

            // PENDING or PROCESSING: retry using the same payment ID.
        } else {

            // Create a new payment record.
            payment = new Payment();

            payment.setSenderUserId(senderUserId);
            payment.setSourceWalletId(request.sourceWalletId());
            payment.setDestinationWalletId(request.destinationWalletId());
            payment.setAmount(request.amount());
            payment.setCurrency(request.currency());
            payment.setDescription(request.description());
            payment.setIdempotencyKey(idempotencyKey);
            payment.setStatus(PaymentStatus.PENDING);

            payment = paymentRepository.save(payment);
        }

        // Persist PROCESSING before calling Wallet Service.
        payment.setStatus(PaymentStatus.PROCESSING);
        payment.setFailureReason(null);
        payment.setUpdatedAt(LocalDateTime.now());

        payment = paymentRepository.save(payment);

        try {

            // Call Wallet Service.
            callWalletService(payment, accessToken);

            // Wallet transfer succeeded.
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setFailureReason(null);
            payment.setUpdatedAt(LocalDateTime.now());

            payment = paymentRepository.save(payment);
            notificationService.syncPaymentNotification(payment);

            return PaymentResponse.from(payment);

        } catch (HttpClientErrorException ex) {

            int statusCode = ex.getStatusCode().value();

            // Definite payment/business errors.
            if (statusCode == 400
                    || statusCode == 404
                    || statusCode == 409
                    || statusCode == 422) {

                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(truncate(ex.getResponseBodyAsString()));
                payment.setUpdatedAt(LocalDateTime.now());

                payment = paymentRepository.save(payment);
                notificationService.syncPaymentNotification(payment);

                return PaymentResponse.from(payment);
            }

            // Authentication/configuration errors are not treated
            // as a definite wallet transfer failure.
            payment.setStatus(PaymentStatus.PENDING);
            payment.setFailureReason("Wallet Service request could not be confirmed");
            payment.setUpdatedAt(LocalDateTime.now());

            paymentRepository.save(payment);
            notificationService.syncPaymentNotification(payment);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Could not confirm the wallet transfer. Retry with the same Idempotency-Key."
            );

        } catch (ResourceAccessException ex) {

            // Timeout or connection failure.
            // Wallet Service might have completed the transfer.
            // Keep PENDING so a retry can safely use the same payment ID.
            payment.setStatus(PaymentStatus.PENDING);
            payment.setFailureReason("Wallet Service response was not received");
            payment.setUpdatedAt(LocalDateTime.now());

            paymentRepository.save(payment);
            notificationService.syncPaymentNotification(payment);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Wallet Service response was not received. Retry with the same Idempotency-Key."
            );

        } catch (RestClientException ex) {

            // Other communication/server errors.
            payment.setStatus(PaymentStatus.PENDING);
            payment.setFailureReason("Wallet Service communication error");
            payment.setUpdatedAt(LocalDateTime.now());

            paymentRepository.save(payment);
            notificationService.syncPaymentNotification(payment);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Wallet Service is temporarily unavailable. Retry with the same Idempotency-Key."
            );
        }
    }

    private void callWalletService(Payment payment, String accessToken) {

        WalletTransferRequest request = new WalletTransferRequest(
                payment.getId(),
                payment.getSourceWalletId(),
                payment.getDestinationWalletId(),
                payment.getAmount(),
                payment.getCurrency()
        );

        restClient.post()
                .uri(walletServiceBaseUrl + "/api/wallets/transfer")
                .header("Authorization", "Bearer " + accessToken)
                .header("X-Internal-Service-Key", internalServiceKey)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    private String truncate(String value) {
        if (value == null || value.isBlank()) {
            return "Wallet Service rejected the transfer";
        }

        return value.length() > 500 ? value.substring(0, 500) : value;
    }

    // Request body expected by Wallet Service.
    private record WalletTransferRequest(
            String paymentId,
            String sourceWalletId,
            String destinationWalletId,
            java.math.BigDecimal amount,
            String currency
    ) {
    }

    // Existing payment lookup.
    public PaymentResponse getPaymentById(
            String paymentId,
            String senderUserId
    ) {

        Payment payment = paymentRepository
                .findByIdAndSenderUserId(paymentId, senderUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        return PaymentResponse.from(payment);
    }

    // Existing paginated payment history.
    public Page<PaymentResponse> getMyPayments(
            String senderUserId,
            Pageable pageable
    ) {

        Page<Payment> payments =
                paymentRepository.findBySenderUserIdOrderByCreatedAtDesc(
                        senderUserId,
                        pageable
                );

        return payments.map(PaymentResponse::from);
    }

    public RecipientResponse lookupRecipient(String email, String senderUserId) {

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recipient email is required"
            );
        }

        String normalizedEmail = email.trim().toLowerCase();

        try {
            // 1. Find recipient in Auth Service
            InternalUserResponse user = restClient.get()
                    .uri(authServiceBaseUrl
                                    + "/internal/users/lookup?email={email}",
                            normalizedEmail)
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .retrieve()
                    .body(InternalUserResponse.class);

            if (user == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Recipient not found"
                );
            }

            // 2. Prevent self-transfer
            if (user.userId().equals(senderUserId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "You cannot send money to yourself"
                );
            }

            // 3. Find recipient wallet in Wallet Service
            RecipientWallet wallet = restClient.get()
                    .uri(walletServiceBaseUrl
                                    + "/api/wallets/internal/wallets/recipient/{userId}",
                            user.userId())
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .retrieve()
                    .body(RecipientWallet.class);

            if (wallet == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Recipient wallet not found"
                );
            }

            // 4. Return safe recipient details
            return new RecipientResponse(
                    user.userId(),
                    user.fullName(),
                    user.email(),
                    wallet.walletId(),
                    wallet.walletNumber(),
                    wallet.walletType(),
                    wallet.currency()
            );

        } catch (HttpClientErrorException.NotFound ex) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Recipient not found or does not have an active wallet"
            );
        }
        catch (HttpClientErrorException ex) {

            System.out.println("Service Error Status: " + ex.getStatusCode());
            System.out.println("Service Error Body: " + ex.getResponseBodyAsString());

            throw new ResponseStatusException(
                    ex.getStatusCode(),
                    "Recipient lookup failed: " + ex.getResponseBodyAsString()
            );
        }
        catch (RestClientException ex) {

            ex.printStackTrace();

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Recipient lookup service communication failed"
            );
        }
    }
}