import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { SseService } from '../../../core/services/sse.service';

@Component({
  selector: 'app-notification-bell',
  standalone: true,
  imports: [DatePipe],
  template: `
    <div class="notif-wrap">
      <button class="icon-btn" type="button" (click)="open.set(!open())" aria-label="Notifications">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/>
          <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
        </svg>
        @if (sse.unreadCount() > 0) {
          <span class="badge">{{ sse.unreadCount() }}</span>
        }
      </button>
      @if (open()) {
        <div class="dropdown">
          <div class="row-between">
            <strong>Updates</strong>
            <button class="text-button" type="button" (click)="sse.markAllRead()">Mark all read</button>
          </div>
          @if (!sse.notifications().length) {
            <p class="muted" style="margin:10px 0 0">You're all caught up.</p>
          }
          <div class="list">
            @for (n of sse.notifications().slice(0, 15); track n.id) {
              <div class="item" [class.unread]="!n.read">
                <strong>{{ n.title }}</strong>
                <div class="muted">{{ n.message }}</div>
                <div class="row-between" style="margin-top:6px">
                  <small class="muted">{{ n.createdAt | date:'short' }}</small>
                  @if (!n.read) {
                    <button class="text-button" type="button" (click)="sse.markRead(n.id)">Mark read</button>
                  }
                </div>
              </div>
            }
          </div>
        </div>
      }
    </div>
  `,
  styles: [`
    .notif-wrap { position: relative; }
    .icon-btn {
      position: relative;
      display: inline-grid;
      place-items: center;
      width: 34px;
      height: 34px;
      border: 1px solid var(--line);
      border-radius: 999px;
      background: var(--surface);
      color: var(--ink);
      cursor: pointer;
    }
    .icon-btn:hover { background: var(--surface-subtle); }
    .badge {
      position: absolute;
      top: -4px;
      right: -4px;
      min-width: 17px;
      height: 17px;
      padding: 0 4px;
      border-radius: 999px;
      background: var(--danger);
      color: var(--danger-foreground);
      font-size: 10px;
      font-weight: 700;
      display: grid;
      place-items: center;
    }
    .dropdown {
      position: absolute;
      right: 0;
      top: 42px;
      width: 340px;
      max-height: 380px;
      overflow: auto;
      z-index: 600;
      padding: 16px;
      border: 1px solid var(--line);
      border-radius: 18px;
      background: var(--surface);
      box-shadow: var(--shadow-lg);
    }
    .list { display: grid; gap: 10px; margin-top: 12px; }
    .item { padding: 12px; border: 1px solid var(--line); border-radius: 12px; font-size: 12.5px; }
    .item.unread { border-left: 3px solid var(--accent); background: var(--accent-soft); }
  `],
})
export class NotificationBellComponent {
  readonly sse = inject(SseService);
  readonly open = signal(false);
}
