import { Injectable, inject, signal } from '@angular/core';
import { NotificationItem } from '../models/api.models';
import { ApiService } from './api.service';

@Injectable({ providedIn: 'root' })
export class SseService {
  private readonly api = inject(ApiService);
  private source: EventSource | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private backoffMs = 2000;
  private active = false;

  readonly notifications = signal<NotificationItem[]>([]);
  readonly unreadCount = signal<number>(0);

  start(): void {
    if (this.active) return;
    this.active = true;
    this.refreshList();
    this.connect();
  }

  stop(): void {
    this.active = false;
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    this.source?.close();
    this.source = null;
    this.notifications.set([]);
    this.unreadCount.set(0);
  }

  refreshList(): void {
    this.api.getNotifications().subscribe({
      next: (res) => {
        this.notifications.set(res.items ?? []);
        this.unreadCount.set(res.unreadCount ?? 0);
      },
      error: () => {},
    });
  }

  markRead(id: number): void {
    this.api.markNotificationRead(id).subscribe({ next: () => this.refreshList() });
  }

  markAllRead(): void {
    this.api.markAllNotificationsRead().subscribe({ next: () => this.refreshList() });
  }

  private connect(): void {
    if (!this.active) return;
    this.source?.close();
    this.api.createStreamTicket().subscribe({
      next: ({ ticket }) => {
        if (!this.active) return;
        this.backoffMs = 2000;
        const es = new EventSource(`/api/notifications/stream?ticket=${encodeURIComponent(ticket)}`);
        es.addEventListener('notification', () => this.refreshList());
        es.onerror = () => {
          es.close();
          this.source = null;
          this.scheduleReconnect();
        };
        this.source = es;
      },
      error: () => this.scheduleReconnect(),
    });
  }

  private scheduleReconnect(): void {
    if (!this.active || this.reconnectTimer) return;
    const delay = this.backoffMs;
    this.backoffMs = Math.min(this.backoffMs * 2, 30000);
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null;
      this.connect();
    }, delay);
  }
}

