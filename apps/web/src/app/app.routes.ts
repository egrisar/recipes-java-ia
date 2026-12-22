import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { Account } from './pages/account/account';
import { ForgotPassword } from './pages/forgot-password/forgot-password';
import { Home } from './pages/home/home';
import { Login } from './pages/login/login';
import { NotFound } from './pages/not-found/not-found';
import { Register } from './pages/register/register';
import { ResetPassword } from './pages/reset-password/reset-password';
import { VerifyEmail } from './pages/verify-email/verify-email';

export const routes: Routes = [
  { path: '', component: Home },
  { path: 'inscription', component: Register },
  { path: 'verifier-email', component: VerifyEmail },
  { path: 'connexion', component: Login },
  { path: 'mot-de-passe-oublie', component: ForgotPassword },
  { path: 'reinitialiser-mot-de-passe', component: ResetPassword },
  { path: 'compte', component: Account, canActivate: [authGuard] },
  { path: '**', component: NotFound },
];
