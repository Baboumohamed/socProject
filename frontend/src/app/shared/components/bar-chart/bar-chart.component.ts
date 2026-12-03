import { Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-bar-chart',
  standalone: true,
  template: `
    <svg class="svg-chart" [attr.viewBox]="'0 0 300 ' + height()" [attr.aria-label]="title()">
      @for (row of rows(); track row.label; let i = $index) {
        <g>
          <text x="0" [attr.y]="i * 24 + 14" font-size="10" fill="currentColor">{{ row.label }}</text>
          <rect x="125" [attr.y]="i * 24 + 4" [attr.width]="row.width" height="13" rx="3" fill="#88ae45" />
          <text [attr.x]="131 + row.width" [attr.y]="i * 24 + 14" font-size="10" fill="currentColor">{{ row.value }}</text>
        </g>
      }
    </svg>
  `,
  styles: [`.svg-chart { width: 100%; height: auto; display: block; }`],
})
export class BarChartComponent {
  readonly title = input('Chart');
  readonly data = input<Record<string, number>>({});

  readonly rows = computed(() => {
    const entries = Object.entries(this.data());
    const max = Math.max(1, ...entries.map(([, v]) => Number(v) || 0));
    return entries.map(([label, raw]) => {
      const value = Number(raw) || 0;
      return {
        label: label.slice(0, 20),
        value,
        width: Math.max(2, Math.round((value / max) * 140)),
      };
    });
  });

  readonly height = computed(() => Math.max(36, this.rows().length * 24 + 8));
}
