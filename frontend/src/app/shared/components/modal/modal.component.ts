import { Component, input, output } from '@angular/core';

@Component({
  selector: 'app-modal',
  standalone: true,
  template: `
    @if (open()) {
      <div class="backdrop" (click)="closed.emit()">
        <div class="dialog" (click)="$event.stopPropagation()" role="dialog" aria-modal="true">
          <div class="row-between">
            <h3>{{ title() }}</h3>
            <button class="text-button" type="button" (click)="closed.emit()">Close</button>
          </div>
          <ng-content />
        </div>
      </div>
    }
  `,
  styles: [`
    .backdrop { position: fixed; inset: 0; z-index: 900; background: rgba(0,0,0,.45); display: grid; place-items: center; padding: 20px; }
    .dialog { width: min(640px, 100%); max-height: 85vh; overflow: auto; padding: 22px; border-radius: 14px; border: 1px solid var(--line); background: var(--surface); }
    h3 { margin: 0; font-size: 17px; }
  `],
})
export class ModalComponent {
  readonly open = input.required<boolean>();
  readonly title = input('');
  readonly closed = output<void>();
}
