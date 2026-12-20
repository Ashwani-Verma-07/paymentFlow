
import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import {
  PaymentService,
  PaymentResponse
} from '../../core/services/payment';

@Component({
  selector: 'app-transactions',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './transactions.html',
  styleUrl: './transactions.css'
})
export class TransactionsComponent implements OnInit {

  transactions: PaymentResponse[] = [];
  filteredTransactions: PaymentResponse[] = [];

  loading = false;
  errorMessage = '';

  searchTerm = '';

  currentPage = 0;
  pageSize = 10;
  totalPages = 0;
  totalElements = 0;

  selectedTransaction: PaymentResponse | null = null;

  constructor(private paymentService: PaymentService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.loadTransactions();
  }

  loadTransactions(): void {
    this.loading = true;
    this.errorMessage = '';

    this.paymentService
      .getMyPayments(this.currentPage, this.pageSize)
      .subscribe({
        next: (response: any) => {
          this.transactions = response.content ?? [];
          this.totalPages = response.totalPages ?? 0;
          this.totalElements = response.totalElements ?? 0;

          this.applySearch();
          this.loading = false;
          this.cdr.detectChanges();
        },
        error: (error) => {
          console.error('Unable to load transactions:', error);
          this.errorMessage =
            error.error?.message ||
            'Unable to load transactions. Please try again.';
          this.loading = false;
           this.cdr.detectChanges();
        }
      });
  }

  applySearch(): void {
    const term = this.searchTerm.trim().toLowerCase();

    if (!term) {
      this.filteredTransactions = [...this.transactions];
      return;
    }

    this.filteredTransactions = this.transactions.filter(transaction =>
      transaction.paymentId.toLowerCase().includes(term) ||
      (transaction.description ?? '').toLowerCase().includes(term) ||
      transaction.status.toLowerCase().includes(term)
    );
  }

  onSearchChange(): void {
    this.applySearch();
  }

  goToPage(page: number): void {
    if (
      page < 0 ||
      page >= this.totalPages ||
      this.loading
    ) {
      return;
    }

    this.currentPage = page;
    this.loadTransactions();
  }

  refreshTransactions(): void {
    this.loadTransactions();
  }

  openDetails(transaction: PaymentResponse): void {
    this.selectedTransaction = transaction;
  }

  closeDetails(): void {
    this.selectedTransaction = null;
  }

  getStatusClass(status: string): string {
    switch (status?.toUpperCase()) {
      case 'COMPLETED':
        return 'status-completed';

      case 'FAILED':
        return 'status-failed';

      case 'PENDING':
        return 'status-pending';

      case 'PROCESSING':
        return 'status-processing';

      default:
        return 'status-default';
    }
  }

  get pageNumbers(): number[] {
    return Array.from(
      { length: this.totalPages },
      (_, index) => index
    );
  }

  get showingFrom(): number {
    return this.totalElements === 0
      ? 0
      : this.currentPage * this.pageSize + 1;
  }

  get showingTo(): number {
    return Math.min(
      (this.currentPage + 1) * this.pageSize,
      this.totalElements
    );
  }

  trackByPaymentId(
    index: number,
    transaction: PaymentResponse
  ): string {
    return transaction.paymentId;
  }
}
