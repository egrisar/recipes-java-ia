import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { Capacitor } from '@capacitor/core';
import {
  IonCard,
  IonCardContent,
  IonCardHeader,
  IonCardTitle,
  IonContent,
  IonHeader,
  IonTitle,
  IonToolbar,
} from '@ionic/angular';
import { ApiService } from '../../core/api/api.service';
import { resolveApiBaseUrl } from '../../core/config/api-base';

@Component({
  selector: 'app-home',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [IonHeader, IonToolbar, IonTitle, IonContent, IonCard, IonCardHeader, IonCardTitle, IonCardContent],
  template: `
    <ion-header>
      <ion-toolbar>
        <ion-title>Carnet de recettes</ion-title>
      </ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      <ion-card>
        <ion-card-header>
          <ion-card-title>Liaison avec l'API</ion-card-title>
        </ion-card-header>
        <ion-card-content>
          @switch (status()) {
            @case ('loading') {
              <p>Connexion à l'API…</p>
            }
            @case ('ok') {
              <p data-testid="ping-result">API disponible : {{ message() }}</p>
            }
            @case ('error') {
              <p role="alert">L'API est injoignable pour le moment.</p>
            }
          }
          <p data-testid="platform">Plateforme : {{ platform }}</p>
          <p data-testid="api-base">Adresse de l'API : {{ apiBase }}</p>
        </ion-card-content>
      </ion-card>
    </ion-content>
  `,
})
export class Home implements OnInit {
  private readonly api = inject(ApiService);

  protected readonly platform = Capacitor.getPlatform();
  protected readonly apiBase = resolveApiBaseUrl() || '(même origine)';
  protected readonly status = signal<'loading' | 'ok' | 'error'>('loading');
  protected readonly message = signal('');

  ngOnInit(): void {
    this.api.ping().subscribe({
      next: (response) => {
        this.message.set(response.message);
        this.status.set('ok');
      },
      error: () => this.status.set('error'),
    });
  }
}
