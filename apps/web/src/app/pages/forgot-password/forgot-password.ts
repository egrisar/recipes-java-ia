import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorCode, messageForCode } from '../../core/errors/api-error';

@Component({
  selector: 'app-forgot-password',
  imports: [ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Mot de passe oublié</h1>
    @if (sent()) {
      <p role="status">Si un compte existe pour cette adresse, un lien de réinitialisation vient d'être envoyé.</p>
    } @else {
      <form [formGroup]="form" (ngSubmit)="submit()">
        <label>
          Adresse e-mail
          <input type="email" formControlName="email" autocomplete="email" />
        </label>
        <button type="submit" [disabled]="form.invalid || busy()">Envoyer le lien</button>
      </form>
      @if (error()) {
        <p role="alert">{{ error() }}</p>
      }
    }
    <p><a routerLink="/connexion">Retour à la connexion</a></p>
  `,
})
export class ForgotPassword {
  private readonly auth = inject(AuthService);

  protected readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
  });
  protected readonly busy = signal(false);
  protected readonly sent = signal(false);
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    if (this.form.invalid) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.auth.forgotPassword(this.form.getRawValue().email).subscribe({
      next: () => this.sent.set(true),
      error: (err) => {
        this.busy.set(false);
        this.error.set(messageForCode(apiErrorCode(err)));
      },
    });
  }
}
