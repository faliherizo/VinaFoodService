import type { JourneePaquet, ProductionPaquet } from "../modele/Synchronisation";

/** Quantité lue d'une saisie : absente (champ vide facultatif), valide, ou invalide (vide requis, négative, illisible). */
export type QuantiteLue = { readonly estValide: true; readonly valeur: number | null } | { readonly estValide: false };

/** Lit une quantité saisie sur la tablette ; la virgule décimale est acceptée (fr-CA). */
export function lireQuantite(saisie: string, estRequise: boolean): QuantiteLue {
  const texte = saisie.trim().replace(",", ".");
  if (texte === "") return estRequise ? { estValide: false } : { estValide: true, valeur: null };
  const valeur = Number(texte);
  return Number.isFinite(valeur) && valeur >= 0 ? { estValide: true, valeur } : { estValide: false };
}

/** Texte facultatif : vide, il part absent. */
export function texteFacultatif(saisie: string): string | null {
  const texte = saisie.trim();
  return texte === "" ? null : texte;
}

/** Mets planifiés d'un type de repas du jour, dans l'ordre du registre téléchargé. */
export function metsDuRepas(journee: JourneePaquet, typeRepasId: string): readonly ProductionPaquet[] {
  return journee.productions.filter((production) => production.typeRepasId === typeRepasId);
}

/** Premier type de repas qui compte au moins un mets planifié (choix par défaut), vide s'il n'y en a aucun. */
export function premierRepasPlanifie(journee: JourneePaquet): string {
  return journee.typesRepas.find((type) => metsDuRepas(journee, type.id).length > 0)?.id ?? "";
}
