
import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/services/auth.service';
import { WalletService, Wallet } from '../../core/services/wallet';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './profile.html',
  styleUrl: './profile.css'
})
export class ProfileComponent implements OnInit {

  user: any = null;
  wallets: Wallet[] = [];

  loading = true;
  errorMessage = '';

  constructor(
    private authService: AuthService,
    private walletService: WalletService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.user = this.authService.getUser();
    this.loadWallets();
  }

  loadWallets(): void {
    this.walletService.getWallets().subscribe({
      next: (response) => {
        this.wallets = response;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Wallet loading failed:', error);
        this.errorMessage = 'Unable to load wallet information.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  get totalBalance(): number {
    return this.wallets
      .filter(wallet => wallet.currency === 'INR')
      .reduce((total, wallet) => total + Number(wallet.availableBalance), 0);
  }

  get activeWallets(): number {
    return this.wallets.filter(wallet => wallet.status === 'ACTIVE').length;
  }

  get initials(): string {
    if (!this.user?.fullName) return 'U';

    return this.user.fullName
      .split(' ')
      .map((part: string) => part.charAt(0))
      .join('')
      .substring(0, 2)
      .toUpperCase();
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
