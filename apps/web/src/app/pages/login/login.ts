import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Se connecter</h1>
    @if (verified()) {
      <p role="status">Votre adresse e-mail est vérifiée. Vous pouvez vous connecter.</p>
    }
    <form [formGroup]="form" (ngSubmit)="submit()">
      <label>
        Adresse e-mail
        <input type="email" formControlName="email" autocomplete="email" />
      </label>
      <label>
        Mot de passe
        <input type="password" formControlName="password" autocomplete="current-password" />
      </label>
      <button type="submit" [disabled]="form.invalid || busy()">Se connecter</button>
    </form>
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    @if (pendingDeletion()) {
      <button type="button" (click)="restore()" [disabled]="busy()">Restaurer mon compte</button>
    }
    <p><a routerLink="/mot-de-passe-oublie">Mot de passe oublié ?</a></p>
    <p>Pas encore de compte ? <a routerLink="/inscription">Créer un compte</a></p>
  `,
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly verified = signal(this.route.snapshot.queryParamMap.get('verifie') === '1');
  protected readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    password: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly pendingDeletion = signal(false);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.pendingDeletion.set(false);
    this.auth.login(email, password).subscribe({
      next: () => this.router.navigate(['/compte']),
      error: (err) => {
        this.busy.set(false);
        const code = apiErrorCode(err);
        this.error.set(messageForCode(code));
        this.pendingDeletion.set(code === 'ACCOUNT_PENDING_DELETION');
      },
    });
  }

  /** Annule la suppression en attente, puis connecte l'utilisateur. */
  protected restore(): void {
    const { email, password } = this.form.getRawValue();
    this.busy.set(true);
    this.auth.restoreAccount(email, password).subscribe({
      next: () => this.submit(),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
