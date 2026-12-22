import { Capacitor } from '@capacitor/core';
import { environment } from '../../../environments/environment';

/**
 * Racine de l'API selon l'environnement d'exécution :
 * - navigateur : chemin relatif, traité par le proxy de développement ;
 * - application Android (Capacitor) : URL absolue, car il n'y a pas de proxy.
 */
export function resolveApiBaseUrl(): string {
  return Capacitor.isNativePlatform() ? environment.nativeApiBaseUrl : environment.apiBaseUrl;
}
