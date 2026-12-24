import type { CauseSansCout, CoutRecette, LigneCout } from "../modele/Cout";

/** Ligne non chiffrée : sa cause est toujours connue. */
export type LigneSansCout = LigneCout & { readonly cause: CauseSansCout };

/**
 * Montant saisi → nombre : la virgule décimale du français est admise ; vide ou illisible donne `null`, que le serveur refuse
 * sur le champ (le client ne double pas sa validation).
 */
export function montantSaisi(saisie: string): number | null {
  const texte = saisie.trim().replace(/\s/g, "").replace(",", ".");
  if (texte === "") return null;
  const valeur = Number(texte);
  return Number.isFinite(valeur) ? valeur : null;
}

/** Montant dans la devise donnée (code ISO 4217 : la devise de tenue du tenant, VF-88), écrit selon la langue. */
export function formaterMontant(montant: number, devise: string, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "currency", currency: devise }).format(montant);
}

/** Lignes qui ne sont pas chiffrées : elles rendent le coût de la recette partiel (jamais comptées à 0 $). */
export function lignesSansCout(cout: CoutRecette): readonly LigneSansCout[] {
  return cout.lignes.filter((ligne): ligne is LigneSansCout => ligne.cause !== null);
}

/** Nombre de recettes au coût partiel parmi celles affichées. */
export function nombrePartiels(couts: readonly CoutRecette[]): number {
  return couts.filter((cout) => cout.estPartiel).length;
}
