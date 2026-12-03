import { Component, inject } from '@angular/core';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  selector: 'app-toast',
  standalone: true,
  template: `
    <div class="toast-stack" aria-live="polite">
      @for (t of toast.toasts(); track t.id) {
        <div class="toast" [class]="'toast ' + t.type">
          <span>{{ t.message }}</span>
          <button type="button" (click)="toast.dismiss(t.id)" aria-label="Dismiss">✕</button>
        </div>
      }
    </div>
  `,
  styles: [`
    .toast-stack { position: fixed; right: 20px; bottom: 20px; z-index: 1000; display: grid; gap: 10px; max-width: 380px; }
    .toast {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 14px;
      padding: 13px 18px;
      border-radius: 14px;
      font-size: 13.5px;
      font-weight: 500;
      background: var(--ink);
      color: var(--paper);
      box-shadow: var(--shadow-lg);
    }
    .toast.error { background: var(--danger); color: var(--danger-foreground); }
    .toast.success { background: var(--success); color: var(--success-foreground); }
    button { border: 0; background: transparent; color: inherit; font-size: 14px; cursor: pointer; }
    button:hover { opacity: 1; }
  `],
})
export class ToastComponent {
  readonly toast = inject(ToastService);
}
