import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/** Navigation commune aux écrans d'administration. */
@Component({
  selector: 'app-admin-nav',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <nav class="admin-nav" aria-label="Administration">
      <a routerLink="/administration">Tableau de bord</a>
      <a routerLink="/administration/referentiels">Référentiels</a>
      <a routerLink="/administration/moderation">Modération</a>
      <a routerLink="/administration/utilisateurs">Comptes</a>
    </nav>
  `,
  styles: `
    .admin-nav { display: flex; flex-wrap: wrap; gap: 0.75rem; margin-bottom: 1.5rem; }
    .admin-nav a { padding: 0.3rem 0.7rem; border-radius: 999px; background: rgba(54, 44, 40, 0.07); border-bottom: none; }
  `,
})
export class AdminNav {}
