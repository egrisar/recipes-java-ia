import { ApplicationConfig, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './core/auth/auth.service';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { authInterceptor } from './core/auth/auth.interceptor';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    // Au chargement, restaure la session à partir du cookie de renouvellement (si présent).
    provideAppInitializer(() => firstValueFrom(inject(AuthService).ensureSession())),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideRouter(routes),
  ],
};
