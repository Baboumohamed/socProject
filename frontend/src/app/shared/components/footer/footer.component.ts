import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../../../core/services/api.service';

@Component({
  selector: 'app-footer',
  standalone: true,
  template: `
    <footer class="footer">
      <span class="brand"><strong>autoinspect</strong> — Independent pre-purchase vehicle inspections</span>
      <div class="links">
        <a href="/api/docs/ui" target="_blank" rel="noopener">API Documentation</a>
        <span class="health" [attr.data-ok]="healthy()">
          <span class="dot"></span>{{ statusText() }}
        </span>
      </div>
    </footer>
  `,
  styles: [`
    .footer { margin-top: auto; padding: 22px 5%; border-top: 1px solid var(--line); display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 12px; font-size: 11px; color: var(--muted); }
    .links { display: flex; align-items: center; gap: 18px; }
    .links a:hover { color: var(--accent); text-decoration: underline; }
    .health { display: inline-flex; align-items: center; gap: 7px; }
    .dot { width: 8px; height: 8px; border-radius: 50%; background: #cb7659; }
    .health[data-ok="true"] .dot { background: #79a63e; }
  `],
})
export class FooterComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly healthy = signal(false);
  readonly statusText = signal('Checking platform status…');

  ngOnInit(): void {
    this.api.getGatewayHealth().subscribe({
      next: (res) => {
        const up = res?.status === 'UP';
        this.healthy.set(up);
        this.statusText.set(up ? 'All platform services reachable' : 'Platform degraded');
      },
      error: () => {
        this.healthy.set(false);
        this.statusText.set('Gateway unreachable');
      },
    });
  }
}
