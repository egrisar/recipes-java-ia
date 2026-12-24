import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CategoryItem,
  RecipeRequest,
  RecipeResponse,
  RecipeSummary,
  ReferenceItem,
} from './recipe.models';

/** Accès aux recettes et aux référentiels. Les appels passent par l'intercepteur d'authentification. */
@Injectable({ providedIn: 'root' })
export class RecipeService {
  private readonly http = inject(HttpClient);

  categories(): Observable<CategoryItem[]> {
    return this.http.get<CategoryItem[]>('/api/v1/categories');
  }

  ingredients(query = '', limit = 100): Observable<ReferenceItem[]> {
    return this.http.get<ReferenceItem[]>('/api/v1/ingredients', {
      params: new HttpParams({ fromObject: { q: query, limit } }),
    });
  }

  createIngredient(name: string): Observable<ReferenceItem> {
    return this.http.post<ReferenceItem>('/api/v1/ingredients', { name });
  }

  units(): Observable<ReferenceItem[]> {
    return this.http.get<ReferenceItem[]>('/api/v1/units');
  }

  mine(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>('/api/v1/recipes/mine');
  }

  get(id: string): Observable<RecipeResponse> {
    return this.http.get<RecipeResponse>(`/api/v1/recipes/${id}`);
  }

  create(body: RecipeRequest): Observable<RecipeResponse> {
    return this.http.post<RecipeResponse>('/api/v1/recipes', body);
  }

  update(id: string, body: RecipeRequest): Observable<RecipeResponse> {
    return this.http.put<RecipeResponse>(`/api/v1/recipes/${id}`, body);
  }

  remove(id: string): Observable<void> {
    return this.http.delete<void>(`/api/v1/recipes/${id}`);
  }

  uploadPhoto(id: string, file: File): Observable<void> {
    const form = new FormData();
    form.append('file', file);
    return this.http.put<void>(`/api/v1/recipes/${id}/photo`, form);
  }

  deletePhoto(id: string): Observable<void> {
    return this.http.delete<void>(`/api/v1/recipes/${id}/photo`);
  }

  /** Export PDF de ma recette : téléchargé en blob (le jeton est nécessaire). */
  pdf(id: string): Observable<Blob> {
    return this.http.get(`/api/v1/recipes/${id}/pdf`, { responseType: 'blob' });
  }

  /** La photo nécessite le token : on la récupère en blob, puis on crée une URL locale. */
  photo(id: string, size: 'thumb' | 'full'): Observable<Blob> {
    return this.http.get(`/api/v1/recipes/${id}/photo`, {
      params: new HttpParams({ fromObject: { size } }),
      responseType: 'blob',
    });
  }
}
