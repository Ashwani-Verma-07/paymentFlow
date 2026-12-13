package com.payflow.wallet.repository;

import com.payflow.wallet.entity.Wallet;
import com.payflow.wallet.entity.WalletType;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :walletId")
    Optional<Wallet> findByIdForUpdate(
            @Param("walletId") String walletId
    );
}