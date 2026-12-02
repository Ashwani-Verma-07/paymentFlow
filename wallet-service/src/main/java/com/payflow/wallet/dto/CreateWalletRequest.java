package com.payflow.wallet.dto;

import jakarta.validation.constraints.*;

public record CreateWalletRequest(

        @NotBlank
        String walletType,

        @NotBlank
        @Pattern(regexp = "INR")
        String currency

) {}