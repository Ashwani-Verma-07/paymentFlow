package com.payflow.wallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TransferRequest(

        @NotBlank
        @Size(max = 36)
        String paymentId,

        @NotBlank
        @Size(max = 36)
        String sourceWalletId,

        @NotBlank
        @Size(max = 36)
        String destinationWalletId,

        @NotNull
        @DecimalMin("0.0001")
        @Digits(integer = 15, fraction = 4)
        BigDecimal amount,

        @NotBlank
        @Size(min = 3, max = 3)
        String currency
) {
}