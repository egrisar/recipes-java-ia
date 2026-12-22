import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface PingResponse {
  message: string;
}

/**
 * Accès à l'API backend. Les chemins sont relatifs : en développement, le serveur
 * Angular les redirige vers le backend (voir proxy.conf.json).
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  ping(): Observable<PingResponse> {
    return this.http.get<PingResponse>('/api/v1/ping');
  }
}
