package com.payflow.wallet.dto;

import java.math.BigDecimal;

public record TransferResponse(
        String paymentId,
        String status,
        String sourceWalletId,
        String destinationWalletId,
        BigDecimal amount,
        String currency
) {
}