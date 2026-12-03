import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-container" style="text-align:center;padding-top:80px">
      <p class="eyebrow">404</p>
      <h2>Page not found</h2>
      <p class="muted">The page you requested does not exist.</p>
      <a class="primary-button" routerLink="/">Back to home</a>
    </div>
  `,
})
export class NotFoundPage {}
