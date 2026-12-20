import type { ArticlePaquet } from "../modele/Synchronisation";

/** Forme d'un numéro de lot du fournisseur, la même qu'au serveur (VF-55) : 1 à 40 caractères, lettres, chiffres, espace, . _ / -. */
const FORME_LOT = /^[A-Za-z0-9][A-Za-z0-9 ._/-]{0,39}$/;

/** Valeurs proposées à la saisie d'un constat hors ligne : quantité livrée, date de péremption, numéro de lot. */
export interface ValeursProposees {
  readonly livree: string;
  readonly peremption: string;
  readonly numeroLot: string;
}

const VIDES: ValeursProposees = { livree: "", peremption: "", numeroLot: "" };

/**
 * Ce que la saisie hors ligne propose pour un article (VF-55, même règle qu'en ligne, VF-53) : pour un article encore à constater, la
 * quantité, la péremption et le lot que l'avis du fournisseur annonce ; rien pour un article déjà constaté ou sans annonce. La personne
 * confirme ou corrige : rien n'est mis en file sans « Enregistrer le constat ».
 */
export function valeursProposees(article: ArticlePaquet | undefined): ValeursProposees {
  const annonce = article?.livree === null ? article.annonce ?? null : null;
  if (annonce === null) return VIDES;
  return { livree: String(annonce.quantite), peremption: annonce.peremptionLe ?? "", numeroLot: annonce.lot ?? "" };
}

/** Numéro de lot saisi : vide (aucun) ou de la forme acceptée par le serveur, espaces de bord retirés. */
export function estLotValide(texte: string): boolean {
  const numero = texte.trim();
  return numero === "" || FORME_LOT.test(numero);
}

/** Texte saisi → valeur envoyée : `null` s'il est vide, sinon sans ses espaces de bord. */
export function texteOuNul(texte: string): string | null {
  const contenu = texte.trim();
  return contenu === "" ? null : contenu;
}
