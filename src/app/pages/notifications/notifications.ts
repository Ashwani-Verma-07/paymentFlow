
import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

interface Notification {
  id: number;
  title: string;
  message: string;
  type: 'SUCCESS' | 'FAILED' | 'PENDING' | 'INFO';
  date: Date;
  read: boolean;
}

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class NotificationsComponent {

  activeFilter = 'ALL';

  notifications: Notification[] = [];

  constructor() {
    this.loadNotifications();
  }

  loadNotifications(): void {
    const saved = localStorage.getItem('payflow_notifications');

    if (saved) {
      this.notifications = JSON.parse(saved);
      return;
    }

    this.notifications = [
      {
        id: 1,
        title: 'Welcome to PayFlow',
        message: 'Your PayFlow account is ready to use.',
        type: 'INFO',
        date: new Date(),
        read: false
      }
    ];

    this.saveNotifications();
  }

  private saveNotifications(): void {
    localStorage.setItem(
      'payflow_notifications',
      JSON.stringify(this.notifications)
    );
  }

  get filteredNotifications(): Notification[] {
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

  markAsRead(notification: Notification): void {
    notification.read = true;
    this.saveNotifications();
  }

  markAllAsRead(): void {
    this.notifications.forEach(n => n.read = true);
    this.saveNotifications();
  }

  deleteNotification(id: number): void {
    this.notifications = this.notifications.filter(n => n.id !== id);
    this.saveNotifications();
  }

  clearAll(): void {
    this.notifications = [];
    this.saveNotifications();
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
