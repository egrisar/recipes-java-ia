import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => controller.verify());

  function signIn(token: string): void {
    auth.login('a@b.test', 'mot-de-passe-long-1').subscribe();
    controller.expectOne('/api/v1/auth/login').flush({ accessToken: token, refreshToken: null, expiresInSeconds: 900 });
  }

  it('ajoute le header Authorization aux appels de l\'API', () => {
    signIn('jeton-1');

    http.get('/api/v1/users/me').subscribe();

    const request = controller.expectOne('/api/v1/users/me');
    expect(request.request.headers.get('Authorization')).toBe('Bearer jeton-1');
    request.flush({});
  });

  it('sur 401, renouvelle la session puis rejoue la requête une seule fois', () => {
    signIn('jeton-ancien');
    let result: unknown;
    http.get('/api/v1/users/me').subscribe((value) => (result = value));

    controller.expectOne('/api/v1/users/me').flush({}, { status: 401, statusText: 'Unauthorized' });
    controller.expectOne('/api/v1/auth/refresh').flush({ accessToken: 'jeton-neuf', refreshToken: null, expiresInSeconds: 900 });

    const retry = controller.expectOne('/api/v1/users/me');
    expect(retry.request.headers.get('Authorization')).toBe('Bearer jeton-neuf');
    retry.flush({ email: 'a@b.test' });

    expect(result).toEqual({ email: 'a@b.test' });
  });

  it('ne renouvelle jamais une requête d\'authentification (pas de boucle)', () => {
    http.post('/api/v1/auth/logout', {}).subscribe({ error: () => undefined });

    const request = controller.expectOne('/api/v1/auth/logout');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({ code: 'X' }, { status: 401, statusText: 'Unauthorized' });
  });
});
