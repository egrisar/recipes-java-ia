import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Home } from './home';

describe('Home', () => {
  let fixture: ComponentFixture<Home>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(Home);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it("affiche la réponse de l'API", () => {
    fixture.detectChanges();
    http.expectOne('/api/v1/ping').flush({ message: 'pong' });
    fixture.detectChanges();

    const text: string = fixture.nativeElement.textContent;
    expect(text).toContain('API disponible : pong');
  });

  it("affiche un message d'erreur si l'API ne répond pas", () => {
    fixture.detectChanges();
    http.expectOne('/api/v1/ping').flush(null, { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    const alert: HTMLElement | null = fixture.nativeElement.querySelector('[role="alert"]');
    expect(alert?.textContent).toContain('injoignable');
  });
});
