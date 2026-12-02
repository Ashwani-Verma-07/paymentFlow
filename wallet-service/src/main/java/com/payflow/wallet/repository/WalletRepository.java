package com.payflow.wallet.repository;

import com.payflow.wallet.entity.Wallet;
import com.payflow.wallet.entity.WalletType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WalletRepository
        extends JpaRepository<Wallet, String> {

    List<Wallet> findByOwnerUserId(String ownerUserId);

    Optional<Wallet> findByIdAndOwnerUserId(
            String id,
            String ownerUserId
    );

    boolean existsByOwnerUserIdAndWalletTypeAndCurrency(
            String ownerUserId,
            WalletType walletType,
            String currency
    );
}