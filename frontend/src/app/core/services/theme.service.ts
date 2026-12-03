import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  readonly theme = signal<'light' | 'dark'>('light');

  constructor() {
    const saved = localStorage.getItem('autoinspect_theme');
    const initial = saved === 'dark' ? 'dark' : 'light';
    this.theme.set(initial);
    document.documentElement.dataset['theme'] = initial;
  }

  toggle(): void {
    const next = this.theme() === 'dark' ? 'light' : 'dark';
    this.theme.set(next);
    document.documentElement.dataset['theme'] = next;
    localStorage.setItem('autoinspect_theme', next);
  }
}

