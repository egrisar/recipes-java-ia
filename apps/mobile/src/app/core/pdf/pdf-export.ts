import { Directory, Filesystem } from '@capacitor/filesystem';
import { Share } from '@capacitor/share';

/**
 * Enregistre le PDF dans le cache de l'application, puis ouvre la feuille de partage Android
 * (enregistrer dans Fichiers, envoyer, imprimer…).
 */
export async function sharePdf(blob: Blob, filename: string): Promise<void> {
  const data = await blobToBase64(blob);
  const written = await Filesystem.writeFile({
    path: filename,
    data,
    directory: Directory.Cache,
    recursive: true,
  });
  await Share.share({
    title: filename,
    url: written.uri,
    dialogTitle: 'Partager la recette',
  });
}

/** Retire le préfixe « data:...;base64, » du résultat de FileReader. */
function blobToBase64(blob: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(reader.error);
    reader.onload = () => {
      const result = String(reader.result ?? '');
      resolve(result.substring(result.indexOf(',') + 1));
    };
    reader.readAsDataURL(blob);
  });
}
