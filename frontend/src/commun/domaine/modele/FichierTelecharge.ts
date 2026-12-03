/** Fichier produit par l'API (export) : nom proposé par le serveur, sans renseignement personnel, et contenu. */
export interface FichierTelecharge {
  readonly nom: string;
  readonly contenu: Blob;
}
