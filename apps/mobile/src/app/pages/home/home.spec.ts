import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { provideIonicAngular } from '@ionic/angular';
import { Home } from './home';

describe('Home', () => {
  let fixture: ComponentFixture<Home>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [provideIonicAngular(), provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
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

  it("indique la plateforme et l'adresse d'API utilisées", () => {
    fixture.detectChanges();
    http.expectOne('/api/v1/ping').flush({ message: 'pong' });
    fixture.detectChanges();

    const text: string = fixture.nativeElement.textContent;
    expect(text).toContain('Plateforme : web');
    expect(text).toContain('Adresse de l');
  });
});
