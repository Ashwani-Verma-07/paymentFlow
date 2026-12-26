package com.payflow.wallet.dto;

public record RecipientWalletResponse (
        String walletId,
        String walletNumber,
        String walletType,
        String currency,
        String status
){}

