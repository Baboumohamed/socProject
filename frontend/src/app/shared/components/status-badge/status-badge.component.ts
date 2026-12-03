import { Component, input } from '@angular/core';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `<span class="badge" [attr.data-status]="status()">{{ status() }}</span>`,
  styles: [`
    .badge { display: inline-block; padding: 4px 10px; border-radius: 999px; font-size: 10px; font-weight: 700; letter-spacing: .4px; background: #edf2e4; color: #3d5618; }
    .badge[data-status="REJECTED"], .badge[data-status="CANCELLED"], .badge[data-status="SUSPENDED"], .badge[data-status="FAIL"] { background: #fbeae7; color: #9b2c1d; }
    .badge[data-status="IN_PROGRESS"], .badge[data-status="SCHEDULED"], .badge[data-status="PASS_WITH_ADVISORIES"] { background: #fef3c7; color: #92400e; }
  `],
})
export class StatusBadgeComponent {
  readonly status = input.required<string>();
}
