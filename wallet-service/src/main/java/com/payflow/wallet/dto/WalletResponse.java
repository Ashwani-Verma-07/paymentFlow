package com.payflow.wallet.dto;

import java.math.BigDecimal;

public record WalletResponse(

        String walletId,
        String walletNumber,
        String walletType,
        String currency,
        BigDecimal availableBalance,
        String status

) {}