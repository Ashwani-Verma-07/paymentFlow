
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface CreatePaymentRequest {
  sourceWalletId: string;
  destinationWalletId: string;
  amount: number;
  currency: string;
  description?: string;
}

export interface PaymentResponse {
  paymentId: string;
  sourceWalletId: string;
  destinationWalletId: string;
  amount: number;
  currency: string;
  status: string;
  description: string;
  createdAt: string;
}

export interface RecipientResponse {
  userId: string;
  fullName: string;
  email: string;
  walletId: string;
  walletNumber: string;
  walletType: string;
  currency: string;
}

@Injectable({
  providedIn: 'root'
})
export class PaymentService {

  private readonly apiUrl = '/api/payments';

  constructor(private http: HttpClient) {}

  lookupRecipient(email: string): Observable<RecipientResponse> {
    const params = new HttpParams().set('email', email.trim());

    return this.http.get<RecipientResponse>(
      `${this.apiUrl}/recipients/lookup`,
      { params }
    );
  }

  createTransfer(
    data: CreatePaymentRequest,
    idempotencyKey: string
  ): Observable<PaymentResponse> {

    const headers = new HttpHeaders({
      'Idempotency-Key': idempotencyKey
    });

    return this.http.post<PaymentResponse>(
      `${this.apiUrl}/transfers`,
      data,
      { headers }
    );
  }

  getMyPayments(page: number = 0, size: number = 10): Observable<any> {
    return this.http.get<any>(
      `${this.apiUrl}/my-payments?page=${page}&size=${size}`
    );
  }

  getPaymentById(paymentId: string): Observable<PaymentResponse> {
    return this.http.get<PaymentResponse>(
      `${this.apiUrl}/${paymentId}`
    );
  }
}
