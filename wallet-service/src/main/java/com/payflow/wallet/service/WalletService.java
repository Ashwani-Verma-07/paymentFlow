package com.payflow.wallet.service;

import com.payflow.wallet.dto.*;
import com.payflow.wallet.entity.*;
import com.payflow.wallet.repository.WalletRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;

    public WalletService(
            WalletRepository walletRepository
    ) {
        this.walletRepository = walletRepository;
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

        if (userRole.equals("CUSTOMER")
                && walletType != WalletType.PERSONAL) {

            throw new IllegalArgumentException(
                    "Customers can create personal wallets only"
            );
        }

        if (userRole.equals("ORGANIZATION")
                && walletType != WalletType.ORGANIZATION) {

            throw new IllegalArgumentException(
                    "Organizations can create organization wallets only"
            );
        }

        if (!userRole.equals("CUSTOMER")
                && !userRole.equals("ORGANIZATION")) {

            throw new IllegalArgumentException(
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
}