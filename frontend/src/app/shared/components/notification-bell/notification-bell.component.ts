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
        🔔
        @if (sse.unreadCount() > 0) {
          <span class="badge">{{ sse.unreadCount() }}</span>
        }
      </button>
      @if (open()) {
        <div class="dropdown">
          <div class="row-between">
            <strong>Notifications</strong>
            <button class="text-button" type="button" (click)="sse.markAllRead()">Mark all read</button>
          </div>
          @if (!sse.notifications().length) {
            <p class="muted" style="margin:8px 0 0">No notifications yet.</p>
          }
          <div class="list">
            @for (n of sse.notifications().slice(0, 15); track n.id) {
              <div class="item" [class.unread]="!n.read">
                <strong>{{ n.title }}</strong>
                <div class="muted">{{ n.message }}</div>
                <div class="row-between" style="margin-top:4px">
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
    .icon-btn { position: relative; display: inline-grid; place-items: center; width: 34px; height: 34px; border: 1px solid var(--line); border-radius: 9px; background: var(--surface); color: var(--ink); cursor: pointer; }
    .badge { position: absolute; top: -5px; right: -5px; min-width: 17px; height: 17px; padding: 0 4px; border-radius: 10px; background: var(--danger); color: #fff; font-size: 9px; font-weight: 700; display: grid; place-items: center; }
    .dropdown { position: absolute; right: 0; top: 42px; width: 320px; max-height: 360px; overflow: auto; z-index: 600; padding: 12px; border: 1px solid var(--line); border-radius: 12px; background: var(--surface); box-shadow: 0 16px 40px rgba(0,0,0,.2); }
    .list { display: grid; gap: 8px; margin-top: 10px; }
    .item { padding: 9px; border: 1px solid var(--line); border-radius: 8px; font-size: 11px; }
    .item.unread { border-left: 3px solid var(--accent); }
  `],
})
export class NotificationBellComponent {
  readonly sse = inject(SseService);
  readonly open = signal(false);
}
