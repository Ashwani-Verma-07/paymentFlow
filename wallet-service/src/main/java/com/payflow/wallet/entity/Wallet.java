package com.payflow.wallet.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "wallets",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_owner_wallet_currency",
                        columnNames = {
                                "owner_user_id",
                                "wallet_type",
                                "currency"
                        }
                )
        }
)
@Data
public class Wallet {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "wallet_number",
            nullable = false,
            unique = true)
    private String walletNumber;

    @Column(name = "owner_user_id",
            nullable = false,
            length = 36)
    private String ownerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "wallet_type", nullable = false)
    private WalletType walletType;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "available_balance",
            precision = 19,
            scale = 4,
            nullable = false)
    private BigDecimal availableBalance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WalletStatus status;

    @Version
    private Long version;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {

        id = UUID.randomUUID().toString();

        createdAt = LocalDateTime.now();
        updatedAt = createdAt;

        if (availableBalance == null) {
            availableBalance = BigDecimal.ZERO;
        }

        if (status == null) {
            status = WalletStatus.ACTIVE;
        }
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Generate getters and setters
}