
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Wallet {
  walletId: string;
  walletNumber: string;
  walletType: string;
  currency: string;
  availableBalance: number;
  status: string;
}

export interface CreateWalletRequest {
  walletType: string;
  currency: string;
}

@Injectable({
  providedIn: 'root'
})
export class WalletService {

  private readonly apiUrl = '/api/wallets';

  

  constructor(private http: HttpClient) {}

  getWallets(): Observable<Wallet[]> {
    return this.http.get<Wallet[]>(this.apiUrl);
  }

  getWalletById(walletId: string): Observable<Wallet> {
    return this.http.get<Wallet>(`${this.apiUrl}/${walletId}`);
  }

  createWallet(data: CreateWalletRequest): Observable<Wallet> {
    return this.http.post<Wallet>(this.apiUrl, data);
  }
}
