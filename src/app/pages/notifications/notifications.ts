import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  NotificationService,
  AppNotification
} from '../../core/services/notification';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class NotificationsComponent implements OnInit {

  activeFilter = 'ALL';
  notifications: AppNotification[] = [];
  loading = false;
  errorMessage = '';

  constructor(private notificationService: NotificationService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.loadNotifications();
  }

  loadNotifications(): void {
    this.loading = true;
    this.errorMessage = '';

    this.notificationService.getNotifications().subscribe({
      next: (response) => {
        this.notifications = response;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.errorMessage = 'Unable to load notifications.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  get filteredNotifications(): AppNotification[] {
    if (this.activeFilter === 'ALL') {
      return this.notifications;
    }

    if (this.activeFilter === 'UNREAD') {
      return this.notifications.filter(n => !n.read);
    }

    return this.notifications.filter(n => n.type === this.activeFilter);
  }

  get unreadCount(): number {
    return this.notifications.filter(n => !n.read).length;
  }

  setFilter(filter: string): void {
    this.activeFilter = filter;
  }

  markAsRead(notification: AppNotification): void {
    if (notification.read) return;

    this.notificationService.markAsRead(notification.id).subscribe({
      next: () => notification.read = true,
      error: () => this.errorMessage = 'Unable to update notification.'
    });
  }

  markAllAsRead(): void {
    this.notificationService.markAllAsRead().subscribe({
      next: () => {
        this.notifications.forEach(n => n.read = true);
        this.cdr.detectChanges();
      },
      error: () => this.errorMessage = 'Unable to update notifications.'
    });
  }

  deleteNotification(id: number): void {
    this.notificationService.deleteNotification(id).subscribe({
      next: () => {
        this.notifications = this.notifications.filter(n => n.id !== id);
        this.cdr.detectChanges();
      },
      error: () => this.errorMessage = 'Unable to delete notification.'
    });
  }

  clearAll(): void {
    this.notificationService.clearAll().subscribe({
      next: () => this.notifications = [],
      error: () => this.errorMessage = 'Unable to clear notifications.'
    });
  }

  getIcon(type: string): string {
    switch (type) {
      case 'SUCCESS': return 'bi-check-circle-fill';
      case 'FAILED': return 'bi-x-circle-fill';
      case 'PENDING': return 'bi-clock-fill';
      default: return 'bi-info-circle-fill';
    }
  }

  getIconClass(type: string): string {
    switch (type) {
      case 'SUCCESS': return 'success-icon';
      case 'FAILED': return 'failed-icon';
      case 'PENDING': return 'pending-icon';
      default: return 'info-icon';
    }
  }
}