import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Ajoute le token Bearer aux appels d'API. Sur une réponse 401, tente un seul renouvellement
 * de session, puis rejoue la requête. Les endpoints /auth ne déclenchent jamais de renouvellement
 * (évite les boucles).
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const isAuthEndpoint = req.url.includes('/api/v1/auth/');

  const withToken = (request: HttpRequest<unknown>, token: string | null) =>
    token && !isAuthEndpoint
      ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : request;

  return next(withToken(req, auth.getAccessToken())).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && !isAuthEndpoint) {
        return auth.refresh().pipe(
          switchMap((renewed) =>
            renewed ? next(withToken(req, auth.getAccessToken())) : throwError(() => error),
          ),
        );
      }
      return throwError(() => error);
    }),
  );
};
