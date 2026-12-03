import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService, SILENT_AUTH_REFRESH } from '../services/auth.service';
import { ToastService } from '../services/toast.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const toast = inject(ToastService);

  const isAuthEndpoint = req.url.startsWith('/api/auth/login')
    || req.url.startsWith('/api/auth/register')
    || req.url.startsWith('/api/auth/refresh');

  const token = auth.accessToken();
  const authedReq = token && !isAuthEndpoint
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authedReq).pipe(
    catchError((err: unknown) => {
      if (err instanceof HttpErrorResponse && err.status === 401 && !isAuthEndpoint && token) {
        return auth.refresh().pipe(
          switchMap((newToken) => {
            if (!newToken) {
              return throwError(() => err);
            }
            const retried = req.clone({ setHeaders: { Authorization: `Bearer ${newToken}` } });
            return next(retried);
          })
        );
      }
      if (err instanceof HttpErrorResponse && err.status !== 404 && !req.context.get(SILENT_AUTH_REFRESH)) {
        const msg = extractErrorMessage(err);
        if (msg && !req.url.includes('/actuator/health')) {
          toast.error(msg);
        }
      }
      return throwError(() => err);
    })
  );
};

export function extractErrorMessage(err: HttpErrorResponse): string {
  const body = err.error as Record<string, unknown> | null;
  if (body && typeof body === 'object') {
    if (typeof body['detail'] === 'string' && body['detail']) return body['detail'];
    if (typeof body['message'] === 'string' && body['message']) return body['message'];
  }
  return err.statusText || `Request failed (${err.status})`;
}

