import { Component, input, output } from '@angular/core';

@Component({
  selector: 'app-modal',
  standalone: true,
  template: `
    @if (open()) {
      <div class="backdrop" (click)="closed.emit()">
        <div class="dialog" (click)="$event.stopPropagation()" role="dialog" aria-modal="true">
          <div class="row-between dialog-head">
            <h3>{{ title() }}</h3>
            <button class="close-btn" type="button" (click)="closed.emit()" aria-label="Close">✕</button>
          </div>
          <ng-content />
        </div>
      </div>
    }
  `,
  styles: [`
    .backdrop {
      position: fixed;
      inset: 0;
      z-index: 900;
      background: rgba(0, 0, 0, .42);
      backdrop-filter: blur(8px);
      display: grid;
      place-items: center;
      padding: 20px;
    }
    .dialog {
      width: min(620px, 100%);
      max-height: 85vh;
      overflow: auto;
      padding: 26px;
      border-radius: 22px;
      border: 1px solid var(--line);
      background: var(--surface);
      box-shadow: var(--shadow-lg);
    }
    .dialog-head { margin-bottom: 16px; }
    h3 { margin: 0; font-size: 19px; font-weight: 600; }
    .close-btn {
      width: 32px;
      height: 32px;
      border-radius: 999px;
      border: 0;
      background: var(--surface-subtle);
      color: var(--ink);
      font-size: 13px;
      cursor: pointer;
    }
    .close-btn:hover { opacity: .8; }
  `],
})
export class ModalComponent {
  readonly open = input.required<boolean>();
  readonly title = input('');
  readonly closed = output<void>();
}
