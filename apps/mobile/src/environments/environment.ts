// Développement. apiBaseUrl vide : le navigateur passe par le proxy de `ng serve`.
// nativeApiBaseUrl : URL utilisée par l'application Android. Sur l'émulateur, localhost
// est redirigé vers la machine hôte par `adb reverse tcp:8080 tcp:8080` (à relancer à chaque
// démarrage de l'émulateur). Alternative : 10.0.2.2:8080 si le mode réseau mirrored de WSL est actif.
export const environment = {
  apiBaseUrl: '',
  nativeApiBaseUrl: 'http://localhost:8080',
};
