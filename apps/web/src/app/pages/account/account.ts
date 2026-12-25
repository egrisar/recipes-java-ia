import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService, Me } from '../../core/auth/auth.service';

@Component({
  selector: 'app-account',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Mon compte</h1>
    @if (me(); as user) {
      <p>Adresse e-mail : {{ user.email }}</p>
      <p>
        @if (user.emailVerified) {
          Adresse vérifiée.
        } @else {
          Adresse non vérifiée. <a routerLink="/verifier-email" [queryParams]="{ email: user.email }">Vérifier</a>
        }
      </p>
    }
    @if (me()?.role === 'ADMIN') {
      <p><a routerLink="/administration">Administration</a></p>
    }
    <p><a routerLink="/mes-recettes">Mes recettes</a> · <a routerLink="/recettes/nouvelle">Nouvelle recette</a></p>
    <button type="button" (click)="logout()">Se déconnecter</button>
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
