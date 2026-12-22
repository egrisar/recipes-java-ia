import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('connexion Web : envoie client=WEB et garde l\'access token en mémoire', () => {
    service.login('a@b.test', 'mot-de-passe-long-1').subscribe();

    const request = http.expectOne('/api/v1/auth/login');
    expect(request.request.body).toEqual({ email: 'a@b.test', password: 'mot-de-passe-long-1', client: 'WEB' });
    request.flush({ accessToken: 'jeton-1', refreshToken: null, expiresInSeconds: 900 });

    expect(service.getAccessToken()).toBe('jeton-1');
    expect(service.isAuthenticated()).toBe(true);
  });

  it('refresh : renouvelle le token à partir du cookie', () => {
    let renewed: boolean | undefined;
    service.refresh().subscribe((result) => (renewed = result));

    http.expectOne('/api/v1/auth/refresh').flush({ accessToken: 'jeton-2', refreshToken: null, expiresInSeconds: 900 });

    expect(renewed).toBe(true);
    expect(service.getAccessToken()).toBe('jeton-2');
  });

  it('refresh : sans session, retourne false sans erreur', () => {
    let renewed: boolean | undefined;
    service.refresh().subscribe((result) => (renewed = result));

    http.expectOne('/api/v1/auth/refresh').flush(
      { code: 'INVALID_REFRESH_TOKEN' },
      { status: 401, statusText: 'Unauthorized' },
    );

    expect(renewed).toBe(false);
    expect(service.isAuthenticated()).toBe(false);
  });

  it('déconnexion : vide la session même si l\'appel échoue', () => {
    service.login('a@b.test', 'mot-de-passe-long-1').subscribe();
    http.expectOne('/api/v1/auth/login').flush({ accessToken: 'jeton-1', refreshToken: null, expiresInSeconds: 900 });

    service.logout().subscribe();
    http.expectOne('/api/v1/auth/logout').flush(null, { status: 500, statusText: 'Erreur' });

    expect(service.getAccessToken()).toBeNull();
  });
});
