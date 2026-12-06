import { ETATS_COMMANDE, type EtatCommande, type LigneCommande } from "../modele/Commande";

/** État reçu du serveur ; un code inconnu devient « INCONNU » (jamais modifiable). */
export function etatCommande(code: string | null | undefined): EtatCommande {
  return ETATS_COMMANDE.find((etat) => etat === code) ?? "INCONNU";
}

/** Seul le brouillon se modifie et se soumet (ADR 0122). */
export function estModifiable(etat: EtatCommande): boolean {
  return etat === "BROUILLON";
}

/**
 * Quantité saisie en unités de commande : virgule ou point décimal, 0 à 99 999, au plus 3 décimales ; `null` si la saisie ne
 * respecte pas ces règles (le serveur les applique de toute façon).
 */
export function quantiteSaisie(texte: string): number | null {
  const normalise = texte.trim().replace(",", ".");
  if (!/^\d{1,5}(\.\d{1,3})?$/.test(normalise)) return null;
  return Number(normalise);
}

/** Montant d'une ligne pour une quantité donnée, au cent. */
export function montantLigne(ligne: LigneCommande, quantite: number): number {
  return Math.round(quantite * ligne.prix * 100) / 100;
}

/** La quantité commandée diffère-t-elle de la proposition calculée ? */
export function estAjustee(ligne: LigneCommande): boolean {
  return ligne.quantite !== ligne.proposee;
}
