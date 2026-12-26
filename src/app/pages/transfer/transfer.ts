import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { NotificationService } from '../../core/services/notification';
import { WalletService, Wallet } from '../../core/services/wallet';
import { PaymentService, CreatePaymentRequest, PaymentResponse } from '../../core/services/payment';

interface Recipient {
  userId: string;
  fullName: string;
  email: string;
  walletId: string;
  walletNumber: string;
  walletType: string;
  currency: string;
}

@Component({
  selector: 'app-transfer',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './transfer.html',
  styleUrl: './transfer.css',
})
export class TransferComponent implements OnInit {
  wallets: Wallet[] = [];

  loadingWallets = false;
  submitting = false;

  errorMessage = '';
  successMessage = '';

  selectedWalletId = '';
  destinationWalletId = '';
  amount: number | null = 0.01;
  description = '';
  recipientEmail = '';
  recipient: Recipient | null = null;
  lookingUpRecipient = false;

  paymentResult: PaymentResponse | null = null;

  // Preserve the exact request and key when a retry is needed.
  pendingTransfer: CreatePaymentRequest | null = null;
  pendingIdempotencyKey: string | null = null;

  showConfirmation = false;

  constructor(
    private walletService: WalletService,
    private paymentService: PaymentService,
    private cdr: ChangeDetectorRef,
    private notificationService: NotificationService,
  ) {}

  ngOnInit(): void {
    this.loadWallets();
  }

  get sourceWallet(): Wallet | undefined {
    return this.wallets.find((wallet) => wallet.walletId === this.selectedWalletId);
  }

  get availableWallets(): Wallet[] {
    return this.wallets.filter((wallet) => wallet.currency === 'INR' && wallet.status === 'ACTIVE');
  }

  loadWallets(): void {
    this.loadingWallets = true;
    this.errorMessage = '';

    this.walletService.getWallets().subscribe({
      next: (response) => {
        this.wallets = response;

        if (!this.selectedWalletId) {
          const firstWallet = this.availableWallets[0];
          this.selectedWalletId = firstWallet?.walletId || '';
        }

        this.loadingWallets = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Wallet loading failed:', error);
        this.errorMessage = 'Unable to load your wallets.';
        this.loadingWallets = false;
      },
    });
  }

  validateTransfer(): boolean {
    this.errorMessage = '';

    if (!this.selectedWalletId) {
      this.errorMessage = 'Please select a source wallet.';
      return false;
    }

    if (!this.recipient || !this.destinationWalletId.trim()) {
      this.errorMessage = 'Please find and select a valid recipient.';
      return false;
    }

    if (this.destinationWalletId.trim() === this.selectedWalletId) {
      this.errorMessage = 'Source and destination wallets cannot be the same.';
      return false;
    }

    if (this.amount === null || !Number.isFinite(this.amount) || this.amount < 0.01) {
      this.errorMessage = 'Minimum transfer amount is ₹0.01.';
      return false;
    }

    if (!/^\d+(\.\d{1,4})?$/.test(String(this.amount))) {
      this.errorMessage = 'Amount can contain a maximum of 4 decimal places.';
      return false;
    }

    if (this.amount > 999999999999999) {
      this.errorMessage = 'Transfer amount is too large.';
      return false;
    }

    if (this.description.length > 255) {
      this.errorMessage = 'Description cannot exceed 255 characters.';
      return false;
    }

    if (!this.sourceWallet) {
      this.errorMessage = 'Please select a valid source wallet.';
      return false;
    }

    if (this.amount > Number(this.sourceWallet.availableBalance)) {
      this.errorMessage = 'Insufficient wallet balance.';
      return false;
    }

    return true;
  }

  reviewTransfer(): void {
    if (this.submitting || this.pendingTransfer) {
      return;
    }

    if (!this.validateTransfer()) {
      return;
    }

    this.showConfirmation = true;
  }

  confirmTransfer(): void {
    if (this.submitting || this.pendingTransfer) {
      return;
    }

    if (!this.validateTransfer()) {
      this.showConfirmation = false;
      return;
    }

    this.pendingTransfer = {
      sourceWalletId: this.selectedWalletId,
      destinationWalletId: this.destinationWalletId.trim(),
      amount: Number(this.amount),
      currency: 'INR',
      description: this.description.trim(),
    };

    this.pendingIdempotencyKey = crypto.randomUUID();

    this.showConfirmation = false;

    this.submitPendingTransfer();
  }

  submitPendingTransfer(): void {
    if (this.submitting || !this.pendingTransfer || !this.pendingIdempotencyKey) {
      return;
    }

    this.submitting = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.paymentResult = null;

    this.paymentService.createTransfer(this.pendingTransfer, this.pendingIdempotencyKey).subscribe({
      next: (response) => {
        this.paymentResult = response;
        this.submitting = false;

        if (response.status === 'COMPLETED') {
          this.successMessage = 'Money transferred successfully!';

          // Refresh wallet balances after successful transfer.
          this.loadWallets();

          this.clearPendingTransfer();
        } else if (response.status === 'PENDING') {
          this.successMessage = 'Your payment is pending. Check the transaction status.';
        } else if (response.status === 'FAILED') {
          this.errorMessage = 'The payment failed.';
          this.clearPendingTransfer();
        } else {
          this.successMessage = `Payment status: ${response.status}`;
        }
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Transfer failed:', error);

        this.submitting = false;

        this.errorMessage =
          error.error?.message ||
          error.error?.error ||
          'Unable to confirm the transfer. You can retry the same request safely.';

        // Keep the original request and idempotency key.
        // Do not generate a new key for this retry.
        this.cdr.detectChanges();
      },
    });
  }

  retryTransfer(): void {
    this.submitPendingTransfer();
  }

  startNewTransfer(): void {
    this.clearPendingTransfer();

    this.destinationWalletId = '';
    this.amount = 0.01;
    this.description = '';

    this.recipientEmail = '';
    this.recipient = null;

    this.errorMessage = '';
    this.successMessage = '';
    this.paymentResult = null;

    this.showConfirmation = false;
  }

  private clearPendingTransfer(): void {
    this.pendingTransfer = null;
    this.pendingIdempotencyKey = null;
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'COMPLETED':
        return 'status-completed';

      case 'FAILED':
        return 'status-failed';

      case 'PENDING':
      case 'PROCESSING':
        return 'status-pending';

      default:
        return 'status-default';
    }
  }

  lookupRecipient(): void {
    this.errorMessage = '';
    this.successMessage = '';
    this.recipient = null;
    this.destinationWalletId = '';

    if (!this.recipientEmail.trim()) {
      this.errorMessage = 'Please enter recipient email.';
      return;
    }

    this.lookingUpRecipient = true;

    this.paymentService.lookupRecipient(this.recipientEmail.trim()).subscribe({
      next: (response) => {
        this.recipient = response;
        this.destinationWalletId = response.walletId;

        this.lookingUpRecipient = false;
        this.cdr.detectChanges();
        console.log(response);
      },
      error: (error) => {
        console.error('Recipient lookup failed:', error);

        this.errorMessage =
          error.error?.message || 'Recipient not found or does not have an active wallet.';

        this.recipient = null;
        this.destinationWalletId = '';
        this.lookingUpRecipient = false;

        this.cdr.detectChanges();
      },
    });
  }
}
