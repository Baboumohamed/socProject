import { Component, input } from '@angular/core';

@Component({
  selector: 'app-loading',
  standalone: true,
  template: `<p class="loading-box" role="status">{{ label() }}</p>`,
  styles: [`
    .loading-box { padding: 24px; text-align: center; color: var(--muted); font-size: 13px; }
  `],
})
export class LoadingComponent {
  readonly label = input('Loading…');
}
