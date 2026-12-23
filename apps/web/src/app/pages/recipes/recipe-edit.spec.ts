import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RecipeEdit } from './recipe-edit';

describe('RecipeEdit', () => {
  let fixture: ComponentFixture<RecipeEdit>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RecipeEdit],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(RecipeEdit);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/v1/categories').flush([]);
    http.expectOne((r) => r.url === '/api/v1/ingredients').flush([]);
    http.expectOne('/api/v1/units').flush([]);
  });

  afterEach(() => http.verify());

  it('refuse l\'enregistrement sans catégorie et n\'envoie rien au serveur', () => {
    const component = fixture.componentInstance as unknown as {
      form: { patchValue(v: object): void };
      submit(): void;
      ingredients: { push(g: unknown): void };
      steps: { push(c: unknown): void };
    };
    component.form.patchValue({ name: 'Crêpes', servings: 4 });
    component.submit();
    fixture.detectChanges();

    http.expectNone((r) => r.method === 'POST');
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain('catégorie');
  });
});
