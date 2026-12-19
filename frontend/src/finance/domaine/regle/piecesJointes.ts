import type { EtatDemande } from "../modele/ControlePrix";

/** Au plus cinq pièces par demande (ADR 0169). */
export const PIECES_MAX = 5;
/** 5 Mio, comme le serveur. */
export const TAILLE_MAXIMALE_PIECE = 5 * 1024 * 1024;
/** Types proposés par le sélecteur de fichier ; le serveur juge le format réel par les octets. */
export const TYPES_PIECE = "application/pdf,image/jpeg,image/png,.pdf,.jpg,.jpeg,.png";
export const PIECE_REQUISE = "finance.piece-jointe.requise";
export const PIECE_TROP_LOURDE = "finance.piece-jointe.taille-invalide";

const CLOSES: readonly EtatDemande[] = ["REFUSEE", "REGLEE"];

/** Une demande refusée ou réglée ne reçoit plus de pièce ; une demande en porte au plus cinq. */
export function peutJoindre(etat: EtatDemande, jointes: number): boolean {
  return !CLOSES.includes(etat) && jointes < PIECES_MAX;
}

export function pieceTropLourde(fichier: Blob): boolean {
  return fichier.size === 0 || fichier.size > TAILLE_MAXIMALE_PIECE;
}
