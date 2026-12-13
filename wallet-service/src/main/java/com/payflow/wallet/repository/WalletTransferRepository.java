package com.payflow.wallet.repository;

import com.payflow.wallet.entity.WalletTransfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WalletTransferRepository
        extends JpaRepository<WalletTransfer, String> {

    Optional<WalletTransfer> findByPaymentId(String paymentId);
}