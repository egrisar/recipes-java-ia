import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { resolveApiBaseUrl } from '../config/api-base';
import { Difficulty, RecipeSummary } from '../recipes/recipe.models';

export interface SearchCriteria {
  query?: string;
  categoryId?: number | null;
  difficulty?: Difficulty | null;
  maxPreparationMinutes?: number | null;
  ingredientIds?: number[];
  sort?: 'name' | 'updated' | 'servings';
  page?: number;
  size?: number;
}

export interface SearchResponse {
  items: RecipeSummary[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface NoteResponse {
  content: string;
  updatedAt: string;
}

/** Carnet personnel : recherche, préférées et notes. */
@Injectable({ providedIn: 'root' })
export class CarnetService {
  private readonly http = inject(HttpClient);

  private url(path: string): string {
    return `${resolveApiBaseUrl()}${path}`;
  }

  search(criteria: SearchCriteria): Observable<SearchResponse> {
    let params = new HttpParams();
    if (criteria.query?.trim()) params = params.set('q', criteria.query.trim());
    if (criteria.categoryId) params = params.set('categoryId', criteria.categoryId);
    if (criteria.difficulty) params = params.set('difficulty', criteria.difficulty);
    if (criteria.maxPreparationMinutes) params = params.set('maxPreparationMinutes', criteria.maxPreparationMinutes);
    for (const id of criteria.ingredientIds ?? []) params = params.append('ingredientIds', id);
    if (criteria.sort) params = params.set('sort', criteria.sort);
    params = params.set('page', criteria.page ?? 0).set('size', criteria.size ?? 20);
    return this.http.get<SearchResponse>(this.url('/api/v1/recipes/search'), { params });
  }

  preferred(): Observable<RecipeSummary[]> {
    return this.http.get<RecipeSummary[]>(this.url('/api/v1/recipes/preferred'));
  }

  setPreferred(recipeId: string, preferred: boolean): Observable<void> {
    const url = this.url(`/api/v1/recipes/${recipeId}/preference`);
    return preferred ? this.http.put<void>(url, {}) : this.http.delete<void>(url);
  }

  note(recipeId: string): Observable<NoteResponse> {
    return this.http.get<NoteResponse>(this.url(`/api/v1/recipes/${recipeId}/note`));
  }

  saveNote(recipeId: string, content: string): Observable<NoteResponse> {
    return this.http.put<NoteResponse>(this.url(`/api/v1/recipes/${recipeId}/note`), { content });
  }

  deleteNote(recipeId: string): Observable<void> {
    return this.http.delete<void>(this.url(`/api/v1/recipes/${recipeId}/note`));
  }
}
