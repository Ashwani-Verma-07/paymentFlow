package com.payflow.wallet.controller;

import com.payflow.wallet.dto.*;
import com.payflow.wallet.service.WalletService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.util.List;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {

    private final WalletService walletService;

    @Value("${payflow.internal-service-key}")
    private String internalServiceKey;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateWalletRequest request
    ) {

        WalletResponse response =
                walletService.createWallet(
                        jwt.getSubject(),
                        jwt.getClaimAsString("role"),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<WalletResponse>> getWallets(
            @AuthenticationPrincipal Jwt jwt
    ) {

        return ResponseEntity.ok(
                walletService.getUserWallets(jwt.getSubject())
        );
    }

    @GetMapping("/{walletId}")
    public ResponseEntity<WalletResponse> getWallet(
            @PathVariable String walletId,
            @AuthenticationPrincipal Jwt jwt
    ) {

        return ResponseEntity.ok(
                walletService.getWalletById(
                        walletId,
                        jwt.getSubject()
                )
        );
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transferMoney(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("X-Internal-Service-Key") String serviceKey,
            @Valid @RequestBody TransferRequest request
    ) {

        boolean validKey = java.security.MessageDigest.isEqual(
                internalServiceKey.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                serviceKey.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );

        if (!validKey) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Unauthorized service request"
            );
        }

        TransferResponse response = walletService.transferMoney(
                jwt.getSubject(),
                request
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/internal/wallets/recipient/{userId}")
    public RecipientWalletResponse getRecipientWallet(
            @PathVariable String userId,
            @RequestHeader("X-Internal-Service-Key") String serviceKey
    ) {
        if (!MessageDigest.isEqual(
                internalServiceKey.getBytes(),
                serviceKey.getBytes()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid service key"
            );
        }

        return walletService.getRecipientWallet(userId);
    }

}