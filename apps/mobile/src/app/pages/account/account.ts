import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { IonButton, IonContent, IonHeader, IonTitle, IonToolbar } from '@ionic/angular';
import { AuthService, Me } from '../../core/auth/auth.service';

@Component({
  selector: 'app-account',
  imports: [RouterLink, IonHeader, IonToolbar, IonTitle, IonContent, IonButton],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <ion-header>
      <ion-toolbar><ion-title>Mon compte</ion-title></ion-toolbar>
    </ion-header>
    <ion-content class="ion-padding">
      @if (me(); as user) {
        <p>Adresse e-mail : {{ user.email }}</p>
        <p>{{ user.emailVerified ? 'Adresse vérifiée.' : 'Adresse non vérifiée.' }}</p>
      }
      <ion-button expand="block" routerLink="/mes-recettes">Mes recettes</ion-button>
      <ion-button expand="block" fill="outline" (click)="logout()">Se déconnecter</ion-button>
    </ion-content>
  `,
})
export class Account {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly me = signal<Me | null>(null);

  constructor() {
    this.auth.me().subscribe((user) => this.me.set(user));
  }

  protected logout(): void {
    this.auth.logout().subscribe(() => this.router.navigate(['/connexion']));
  }
}
