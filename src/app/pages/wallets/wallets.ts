import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { WalletService, Wallet, CreateWalletRequest } from '../../core/services/wallet';

@Component({
  selector: 'app-wallets',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './wallets.html',
  styleUrl: './wallets.css',
})
export class WalletsComponent implements OnInit {
  wallets: Wallet[] = [];

  loading = false;
  creating = false;

  errorMessage = '';
  successMessage = '';

  showCreateForm = false;

  walletType = 'PERSONAL';
  currency = 'INR';

  constructor(
    private walletService: WalletService,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.loadWallets();
  }

  loadWallets(): void {
    console.log('Wallet loading started');

    this.loading = true;
    this.errorMessage = '';

    this.walletService.getWallets().subscribe({
      next: (response) => {
        console.log('API response:', response);

        this.wallets = response;
        this.loading = false;
        this.cdr.detectChanges();

        console.log('Loading status:', this.loading);
        console.log('Wallet count:', this.wallets.length);
      },

      error: (error) => {
        console.error('Wallet API error:', error);

        this.errorMessage = error.error?.message || 'Unable to load wallets.';
        this.cdr.detectChanges();
        this.loading = false;
      },

      complete: () => {
        console.log('Wallet API request completed');
      },
    });
  }

  createWallet(): void {
    this.errorMessage = '';
    this.successMessage = '';

    const request: CreateWalletRequest = {
      walletType: this.walletType,
      currency: this.currency,
    };

    this.creating = true;

    this.walletService.createWallet(request).subscribe({
      next: (response) => {
        this.wallets = [...this.wallets, response];

        this.creating = false;
        this.showCreateForm = false;

        this.successMessage = 'Wallet created successfully!';

        this.walletType = 'PERSONAL';
        this.currency = 'INR';
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Wallet creation failed:', error);

        this.errorMessage = error.error?.message || 'Unable to create wallet.';

        this.creating = false;
        this.cdr.detectChanges();
      },
    });
  }
}
