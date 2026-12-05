import type { Photo } from "../modele/Photo";

/** Plafond par recette (ADR 0117) : la commande d'ajout disparaît une fois atteint ; le serveur le refuse de toute façon (422). */
export const MAXIMUM_PHOTOS = 10;

/** 5 Mio : un fichier plus lourd n'est pas envoyé, le serveur le refuserait après l'avoir reçu. */
export const TAILLE_MAXIMALE_PHOTO = 5 * 1024 * 1024;

/** Types proposés par le sélecteur de fichier ; le serveur lit le type dans les octets, quel que soit celui déclaré. */
export const TYPES_PHOTO = "image/jpeg,image/png";

/** Code du refus local d'un fichier trop lourd : le même que celui du serveur. */
export const PHOTO_TROP_LOURDE = "recette.photo.taille-invalide";
/** Code du refus local d'un ajout sans fichier choisi (le serveur refuse de même un corps vide). */
export const PHOTO_REQUISE = "recette.photo.requise";

export function peutAjouterPhoto(photos: readonly Photo[]): boolean {
  return photos.length < MAXIMUM_PHOTOS;
}

export function estTropLourde(fichier: Blob): boolean {
  return fichier.size > TAILLE_MAXIMALE_PHOTO;
}

/**
 * Type sous lequel envoyer le fichier : le sien s'il est admis ; sinon JPEG, et le serveur, qui lit les octets, refuse ce qui n'est
 * ni JPEG ni PNG en nommant le champ « photo ».
 */
export function typeDEnvoi(fichier: Blob): string {
  return fichier.type === "image/png" ? "image/png" : "image/jpeg";
}

/** Position affichée après un retrait ou un ajout : bornée à l'album, la dernière photographie si la position n'existe plus. */
export function positionBornee(position: number, nombre: number): number {
  return Math.max(0, Math.min(position, nombre - 1));
}
