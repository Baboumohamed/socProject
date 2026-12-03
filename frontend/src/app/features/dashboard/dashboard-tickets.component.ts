import { Component, inject } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';
import { BuyerTicketsComponent } from './buyer-tickets.component';
import { GarageTicketsComponent } from './garage-tickets.component';

@Component({
  selector: 'app-dashboard-tickets',
  standalone: true,
  imports: [BuyerTicketsComponent, GarageTicketsComponent],
  template: `
    @if (auth.role() === 'GARAGE') {
      <app-garage-tickets />
    } @else {
      <app-buyer-tickets />
    }
  `,
})
export class DashboardTicketsComponent {
  readonly auth = inject(AuthService);
}

