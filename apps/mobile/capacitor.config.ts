import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.egrisar.recettes',
  appName: 'Recettes',
  webDir: 'dist/mobile/browser',
  android: {
    // Requis pour appeler l'API en HTTP depuis l'émulateur (10.0.2.2) pendant le développement.
    // À passer à false avant toute distribution : l'API de production doit être en HTTPS.
    allowMixedContent: true,
  },
};

export default config;
