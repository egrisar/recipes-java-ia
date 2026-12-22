import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Créer un compte</h1>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <label>
        Adresse e-mail
        <input type="email" formControlName="email" autocomplete="email" />
      </label>
      <label>
        Mot de passe (12 caractères minimum)
        <input type="password" formControlName="password" autocomplete="new-password" />
      </label>
      <button type="submit" [disabled]="form.invalid || busy()">Créer mon compte</button>
    </form>
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    <p>Déjà inscrit ? <a routerLink="/connexion">Se connecter</a></p>
  `,
})
export class Register {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(12)],
    }),
  });
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.auth.register(email, password).subscribe({
      next: () => this.router.navigate(['/verifier-email'], { queryParams: { email } }),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
