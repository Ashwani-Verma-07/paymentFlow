import { Component, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class RegisterComponent {
  fullName = '';
  email = '';
  password = '';
  phone = '';
  role = 'CUSTOMER';

  errorMessage = '';
  successMessage = '';
  loading = false;

  constructor(
    private authService: AuthService,
    private router: Router,
    private cdr: ChangeDetectorRef,
  ) {}

  onRegister(): void {
    this.errorMessage = '';
    this.successMessage = '';

    const name = this.fullName.trim();
    const email = this.email.trim().toLowerCase();
    const phone = this.phone.trim();

    // Name validation
    if (!name) {
      this.errorMessage = 'Full name is required.';
      return;
    }

    if (name.length < 3 || name.length > 100) {
      this.errorMessage = 'Name must contain 3 to 100 characters.';
      return;
    }

    if (!/^[a-zA-Z]+(?:[a-zA-Z\s.'-]*[a-zA-Z])?$/.test(name)) {
      this.errorMessage = 'Name can contain only letters, spaces, dots, apostrophes and hyphens.';
      return;
    }

    // Email validation
    if (!email) {
      this.errorMessage = 'Email address is required.';
      return;
    }

    if (email.length > 150 || !/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email)) {
      this.errorMessage = 'Please enter a valid email address.';
      return;
    }

    // Password validation
    if (!this.password) {
      this.errorMessage = 'Password is required.';
      return;
    }

    if (this.password.length < 8 || this.password.length > 72) {
      this.errorMessage = 'Password must contain 8 to 72 characters.';
      return;
    }

    if (!/[A-Z]/.test(this.password)) {
      this.errorMessage = 'Password must contain at least one uppercase letter.';
      return;
    }

    if (!/[a-z]/.test(this.password)) {
      this.errorMessage = 'Password must contain at least one lowercase letter.';
      return;
    }

    if (!/[0-9]/.test(this.password)) {
      this.errorMessage = 'Password must contain at least one number.';
      return;
    }

    if (!/[^a-zA-Z0-9]/.test(this.password)) {
      this.errorMessage = 'Password must contain at least one special character.';
      return;
    }

    // Phone validation (optional, but if entered must be valid)
    if (phone && !/^[6-9]\d{9}$/.test(phone)) {
      this.errorMessage = 'Enter a valid 10-digit Indian mobile number.';
      return;
    }

    // Account type validation
    if (!['CUSTOMER', 'VENDOR', 'ORGANIZATION'].includes(this.role)) {
      this.errorMessage = 'Please select a valid account type.';
      return;
    }

    this.loading = true;

    this.authService
      .register({
        fullName: name,
        email,
        password: this.password,
        phone,
        role: this.role,
      })
      .subscribe({
        next: () => {
          this.loading = false;
          this.cdr.detectChanges();
          this.router.navigate(['/dashboard']);
        },
        error: (error) => {
          this.loading = false;

          this.errorMessage =
            error.error?.message || error.error?.error || 'Registration failed. Please try again.';

          this.cdr.detectChanges();
        },
      });
  }

  private showError(message: string): void {
    this.errorMessage = message;
    this.cdr.detectChanges();
  }
}
