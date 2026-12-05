/**
 * Photographie de la présentation attendue d'une recette (EF-07, ADR 0117) : image réencodée par le serveur (JPEG ou PNG, au plus
 * 2 048 px), texte de remplacement obligatoire, rang d'ajout. `version` : la version lue, exigée pour modifier le texte.
 */
export interface Photo {
  readonly id: string;
  readonly rang: number;
  readonly texteRemplacement: string;
  readonly typeMedia: string;
  readonly largeur: number;
  readonly hauteur: number;
  readonly octets: number;
  readonly version: number;
}

/** Fichier déposé et son texte de remplacement. */
export interface DepotPhoto {
  readonly fichier: Blob;
  readonly texteRemplacement: string;
}
