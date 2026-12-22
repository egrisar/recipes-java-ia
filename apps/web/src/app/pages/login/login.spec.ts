import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { Login } from './login';

describe('Login', () => {
  let fixture: ComponentFixture<Login>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(Login);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('affiche un message clair si les identifiants sont incorrects', () => {
    const component = fixture.componentInstance as unknown as {
      form: { setValue(value: { email: string; password: string }): void };
      submit(): void;
    };
    component.form.setValue({ email: 'a@b.test', password: 'mauvais-mot-de-passe' });
    component.submit();

    http.expectOne('/api/v1/auth/login').flush(
      { code: 'INVALID_CREDENTIALS' },
      { status: 401, statusText: 'Unauthorized' },
    );
    fixture.detectChanges();

    const alert: HTMLElement | null = fixture.nativeElement.querySelector('[role="alert"]');
    expect(alert?.textContent).toContain('Adresse e-mail ou mot de passe incorrect');
  });

  it('propose la restauration si le compte est en cours de suppression', () => {
    const component = fixture.componentInstance as unknown as {
      form: { setValue(value: { email: string; password: string }): void };
      submit(): void;
      pendingDeletion(): boolean;
    };
    component.form.setValue({ email: 'a@b.test', password: 'mot-de-passe-long-1' });
    component.submit();

    http.expectOne('/api/v1/auth/login').flush(
      { code: 'ACCOUNT_PENDING_DELETION' },
      { status: 403, statusText: 'Forbidden' },
    );
    fixture.detectChanges();

    expect(component.pendingDeletion()).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Restaurer mon compte');
  });
});
