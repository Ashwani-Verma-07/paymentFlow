package com.payflow.wallet.service;

import com.payflow.wallet.dto.*;
import com.payflow.wallet.entity.*;
import com.payflow.wallet.repository.WalletRepository;

import com.payflow.wallet.repository.WalletTransferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransferRepository walletTransferRepository;

    public WalletService(
            WalletRepository walletRepository,
            WalletTransferRepository walletTransferRepository
    ) {
        this.walletRepository = walletRepository;
        this.walletTransferRepository = walletTransferRepository;
    }

    @Transactional
    public WalletResponse createWallet(
            String userId,
            String userRole,
            CreateWalletRequest request
    ) {

        WalletType walletType;

        try {
            walletType = WalletType.valueOf(
                    request.walletType().trim().toUpperCase()
            );
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "Invalid wallet type"
            );
        }

        // Validate the wallet type against the
        // authenticated user's role.

        switch (userRole.trim().toUpperCase()) {

            case "CUSTOMER" -> {
                if (walletType != WalletType.PERSONAL) {
                    throw new IllegalArgumentException(
                            "Customers can create personal wallets only"
                    );
                }
            }

            case "VENDOR" -> {
                if (walletType != WalletType.VENDOR) {
                    throw new IllegalArgumentException(
                            "Vendors can create vendor wallets only"
                    );
                }
            }

            case "ORGANIZATION" -> {
                if (walletType != WalletType.ORGANIZATION) {
                    throw new IllegalArgumentException(
                            "Organizations can create organization wallets only"
                    );
                }
            }

            default -> throw new IllegalArgumentException(
                    "This role cannot create wallets"
            );
        }

        if (!request.currency().equalsIgnoreCase("INR")) {
            throw new IllegalArgumentException(
                    "Only INR wallets are currently supported"
            );
        }

        String currency = "INR";

        if (walletRepository
                .existsByOwnerUserIdAndWalletTypeAndCurrency(
                        userId, walletType, currency
                )) {

            throw new IllegalArgumentException(
                    "Wallet already exists"
            );
        }

        Wallet wallet = new Wallet();

        wallet.setWalletNumber(
                "PF" + UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 16)
                        .toUpperCase()
        );

        wallet.setOwnerUserId(userId);
        wallet.setWalletType(walletType);
        wallet.setCurrency(currency);
        wallet.setAvailableBalance(BigDecimal.ZERO);
        wallet.setStatus(WalletStatus.ACTIVE);

        Wallet savedWallet = walletRepository.save(wallet);

        return convertToResponse(savedWallet);
    }

    public List<WalletResponse> getUserWallets(
            String userId
    ) {

        return walletRepository
                .findByOwnerUserId(userId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    public WalletResponse getWalletById(
            String walletId,
            String userId
    ) {

        Wallet wallet = walletRepository
                .findByIdAndOwnerUserId(walletId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Wallet not found"
                        )
                );

        return convertToResponse(wallet);
    }

    private WalletResponse convertToResponse(
            Wallet wallet
    ) {

        return new WalletResponse(
                wallet.getId(),
                wallet.getWalletNumber(),
                wallet.getWalletType().name(),
                wallet.getCurrency(),
                wallet.getAvailableBalance(),
                wallet.getStatus().name()
        );
    }


    @Transactional
    public TransferResponse transferMoney(
            String senderUserId,
            TransferRequest request
    ) {

        String paymentId = request.paymentId().trim();
        String sourceId = request.sourceWalletId().trim();
        String destinationId = request.destinationWalletId().trim();
        String currency = request.currency().trim().toUpperCase();

        BigDecimal amount = request.amount();

        if (sourceId.equals(destinationId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source and destination wallets must be different"
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transfer amount must be greater than zero"
            );
        }

        if (!currency.equals("INR")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only INR transfers are supported"
            );
        }

        // Fast idempotency check.
        var existingTransfer =
                walletTransferRepository.findByPaymentId(paymentId);

        if (existingTransfer.isPresent()) {
            return validateAndReturnExisting(
                    existingTransfer.get(),
                    senderUserId,
                    sourceId,
                    destinationId,
                    amount,
                    currency
            );
        }

        // Always lock wallets in the same ID order.
        String firstId = sourceId.compareTo(destinationId) < 0
                ? sourceId : destinationId;

        String secondId = sourceId.compareTo(destinationId) < 0
                ? destinationId : sourceId;

        Wallet firstWallet = walletRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"
                ));

        Wallet secondWallet = walletRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"
                ));

        Wallet sourceWallet = firstWallet.getId().equals(sourceId)
                ? firstWallet : secondWallet;

        Wallet destinationWallet = firstWallet.getId().equals(destinationId)
                ? firstWallet : secondWallet;

        // Check again after locking, in case another request
        // processed this payment while we were waiting.
        existingTransfer =
                walletTransferRepository.findByPaymentId(paymentId);

        if (existingTransfer.isPresent()) {
            return validateAndReturnExisting(
                    existingTransfer.get(),
                    senderUserId,
                    sourceId,
                    destinationId,
                    amount,
                    currency
            );
        }

        // Verify ownership of the source wallet.
        if (!sourceWallet.getOwnerUserId().equals(senderUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not own the source wallet"
            );
        }

        if (sourceWallet.getStatus() != WalletStatus.ACTIVE
                || destinationWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Both wallets must be active"
            );
        }

        if (!sourceWallet.getCurrency().equalsIgnoreCase(currency)
                || !destinationWallet.getCurrency().equalsIgnoreCase(currency)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Wallet currency does not match transfer currency"
            );
        }

        // Check sufficient balance.
        if (sourceWallet.getAvailableBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient wallet balance"
            );
        }

        // Debit sender.
        sourceWallet.setAvailableBalance(
                sourceWallet.getAvailableBalance().subtract(amount)
        );

        // Credit receiver.
        destinationWallet.setAvailableBalance(
                destinationWallet.getAvailableBalance().add(amount)
        );

        walletRepository.save(sourceWallet);
        walletRepository.save(destinationWallet);

        // Save the unique payment ID in the same transaction.
        WalletTransfer transfer = new WalletTransfer();

        transfer.setPaymentId(paymentId);
        transfer.setSenderUserId(senderUserId);
        transfer.setSourceWalletId(sourceId);
        transfer.setDestinationWalletId(destinationId);
        transfer.setAmount(amount);
        transfer.setCurrency(currency);

        walletTransferRepository.save(transfer);

        return new TransferResponse(
                paymentId,
                "COMPLETED",
                sourceId,
                destinationId,
                amount,
                currency
        );
    }

    private TransferResponse validateAndReturnExisting(
            WalletTransfer transfer,
            String senderUserId,
            String sourceId,
            String destinationId,
            BigDecimal amount,
            String currency
    ) {

        boolean sameRequest =
                transfer.getSenderUserId().equals(senderUserId)
                        && transfer.getSourceWalletId().equals(sourceId)
                        && transfer.getDestinationWalletId().equals(destinationId)
                        && transfer.getAmount().compareTo(amount) == 0
                        && transfer.getCurrency().equals(currency);

        if (!sameRequest) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment ID has already been used for a different transfer"
            );
        }

        return new TransferResponse(
                transfer.getPaymentId(),
                "COMPLETED",
                transfer.getSourceWalletId(),
                transfer.getDestinationWalletId(),
                transfer.getAmount(),
                transfer.getCurrency()
        );
    }

    public RecipientWalletResponse getRecipientWallet(String userId) {

        return walletRepository.findByOwnerUserId(userId)
                .stream()
                .filter(wallet -> wallet.getStatus() == WalletStatus.ACTIVE)
                .filter(wallet -> "INR".equals(wallet.getCurrency()))
                .findFirst()
                .map(wallet -> new RecipientWalletResponse(
                        wallet.getId(),
                        maskWalletNumber(wallet.getWalletNumber()),
                        wallet.getWalletType().name(),
                        wallet.getCurrency(),
                        wallet.getStatus().name()
                ))
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Recipient does not have an active wallet"
                        )
                );
    }

    private String maskWalletNumber(String walletNumber) {
        if (walletNumber == null || walletNumber.length() <= 4) {
            return "****";
        }

        return "****" + walletNumber.substring(walletNumber.length() - 4);
    }
}