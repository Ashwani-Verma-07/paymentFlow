package com.payflow.payment.dto;

public record RecipientResponse
        (
                String userId,
                String fullName,
                String email,
                String walletId,
                String walletNumber,
                String walletType,
                String currency
        )
{}
