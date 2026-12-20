import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/services/auth.service';
import { WalletService, Wallet } from '../../core/services/wallet';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class DashboardComponent implements OnInit {
  user: any = null;

  wallets: Wallet[] = [];
  loading = true;
  errorMessage = '';

  constructor(
    private authService: AuthService,
    private walletService: WalletService,
    private router: Router,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit(): void {
    this.user = this.authService.getUser();
    this.loadWallets();
  }

  loadWallets(): void {
    this.loading = true;
    this.errorMessage = '';

    this.walletService.getWallets().subscribe({
      next: (response) => {
        this.wallets = response;
        this.loading = false;

        console.log('Wallets received:', response);
        console.log(this.loading);
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Failed to load wallets:', error);

        this.errorMessage = 'Unable to load wallets.';
        this.loading = false;
        this.cdr.detectChanges();
      },
    });
  }

  get totalBalance(): number {
    return this.wallets
      .filter((wallet) => wallet.currency === 'INR')
      .reduce((total, wallet) => total + Number(wallet.availableBalance), 0);
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
