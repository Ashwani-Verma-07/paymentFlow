import { Routes } from '@angular/router';
import { LoginComponent } from './pages/login/login';
import { RegisterComponent } from './pages/register/register';
import { DashboardComponent } from './pages/dashboard/dashboard';
import { WalletsComponent } from './pages/wallets/wallets';
import { authGuard } from './core/guards/auth-guard';
import { TransferComponent } from './pages/transfer/transfer';
import { TransactionsComponent } from './pages/transactions/transactions';
import { ProfileComponent } from './pages/profile/profile';
import { NotificationsComponent } from './pages/notifications/notifications';
export const routes: Routes = [
  {
    path: 'login',
    component: LoginComponent,
  },

  {
    path: 'register',
    component: RegisterComponent,
  },

  {
    path: 'dashboard',
    component: DashboardComponent,
    canActivate: [authGuard],
  },
  {
    path: 'wallets',
    component: WalletsComponent,
    canActivate: [authGuard],
  },
  {
    path: 'transfer',
    component: TransferComponent,
    canActivate: [authGuard],
  },
  {
    path: 'transactions',
    component: TransactionsComponent,
    canActivate: [authGuard],
  },

  {
    path: 'profile',
    component: ProfileComponent,
    canActivate: [authGuard],
  },
  {
    path: 'notifications',
    component: NotificationsComponent,
    canActivate: [authGuard],
  },
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full',
  },

  {
    path: '**',
    redirectTo: 'login',
  },
];
