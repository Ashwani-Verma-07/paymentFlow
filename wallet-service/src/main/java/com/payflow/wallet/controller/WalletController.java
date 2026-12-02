package com.payflow.wallet.controller;

import com.payflow.wallet.dto.*;
import com.payflow.wallet.service.WalletService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {

    private final WalletService walletService;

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
}