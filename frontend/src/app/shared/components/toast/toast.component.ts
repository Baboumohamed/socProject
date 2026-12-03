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
          <button type="button" (click)="toast.dismiss(t.id)" aria-label="Dismiss">×</button>
        </div>
      }
    </div>
  `,
  styles: [`
    .toast-stack { position: fixed; right: 20px; bottom: 20px; z-index: 1000; display: grid; gap: 8px; max-width: 360px; }
    .toast { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 14px; border-radius: 10px; font-size: 12px; font-weight: 600; background: var(--ink); color: var(--paper); box-shadow: 0 12px 32px rgba(0,0,0,.22); }
    .toast.error { background: var(--danger); color: #fff; }
    .toast.success { background: #3f6212; color: #fff; }
    button { border: 0; background: transparent; color: inherit; font-size: 16px; cursor: pointer; }
  `],
})
export class ToastComponent {
  readonly toast = inject(ToastService);
}
