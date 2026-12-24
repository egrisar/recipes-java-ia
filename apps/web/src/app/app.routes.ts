import { Routes } from '@angular/router';
import { RecipeDetail } from './pages/recipes/recipe-detail';
import { RecipeEdit } from './pages/recipes/recipe-edit';
import { RecipesList } from './pages/recipes/recipes-list';
import { SearchPage } from './pages/carnet/search-page';
import { PreferredPage } from './pages/carnet/preferred-page';
import { CookingMode } from './pages/cooking/cooking-mode';
import { CommunitySearch } from './pages/community/community-search';
import { CommunityRecipe } from './pages/community/community-recipe';
import { ProfilePage } from './pages/profile/profile-page';
import { FavoritesPage } from './pages/favorites/favorites-page';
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
  { path: 'mes-recettes', component: RecipesList, canActivate: [authGuard] },
  { path: 'recherche', component: SearchPage, canActivate: [authGuard] },
  { path: 'preferees', component: PreferredPage, canActivate: [authGuard] },
  { path: 'recettes/nouvelle', component: RecipeEdit, canActivate: [authGuard] },
  { path: 'recettes/:id', component: RecipeDetail, canActivate: [authGuard] },
  { path: 'recettes/:id/modifier', component: RecipeEdit, canActivate: [authGuard] },
  { path: 'recettes/:id/cuisine', component: CookingMode, canActivate: [authGuard] },
  { path: 'communaute', component: CommunitySearch },
  { path: 'communaute/recettes/:id', component: CommunityRecipe },
  { path: 'profils/:pseudo', component: ProfilePage },
  { path: 'favoris', component: FavoritesPage, canActivate: [authGuard] },
  { path: '**', component: NotFound },
];
