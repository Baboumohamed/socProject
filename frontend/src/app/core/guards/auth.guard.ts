import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { UserRole } from '../models/api.models';
import { AuthService } from '../services/auth.service';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.tryRestoreSession().pipe(
    map((ok) => (ok ? true : router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } })))
  );
};

export function roleGuard(allowed: UserRole[]): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    return auth.tryRestoreSession().pipe(
      map((ok) => {
        if (!ok) {
          return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
        }
        const role = auth.role();
        if (role && allowed.includes(role)) {
          return true;
        }
        return router.createUrlTree(['/dashboard']);
      })
    );
  };
}

