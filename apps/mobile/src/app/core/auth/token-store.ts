import { Capacitor } from '@capacitor/core';
import { SecureStorage } from '@aparajita/capacitor-secure-storage';
import { InjectionToken } from '@angular/core';

/** Stockage du refresh token. Sur Android : Keystore via le plugin de stockage sécurisé. */
export interface TokenStore {
  getRefreshToken(): Promise<string | null>;
  setRefreshToken(token: string): Promise<void>;
  clear(): Promise<void>;
}

const KEY = 'refresh_token';

export class SecureTokenStore implements TokenStore {
  async getRefreshToken(): Promise<string | null> {
    return SecureStorage.getItem(KEY);
  }

  async setRefreshToken(token: string): Promise<void> {
    await SecureStorage.setItem(KEY, token);
  }

  async clear(): Promise<void> {
    await SecureStorage.removeItem(KEY);
  }
}

/** Mémoire seule : utilisé hors Android (développement dans le navigateur, tests). */
export class MemoryTokenStore implements TokenStore {
  private value: string | null = null;

  async getRefreshToken(): Promise<string | null> {
    return this.value;
  }

  async setRefreshToken(token: string): Promise<void> {
    this.value = token;
  }

  async clear(): Promise<void> {
    this.value = null;
  }
}

export const TOKEN_STORE = new InjectionToken<TokenStore>('TOKEN_STORE', {
  providedIn: 'root',
  factory: () => (Capacitor.isNativePlatform() ? new SecureTokenStore() : new MemoryTokenStore()),
});
