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

/** Lignes qui ne sont pas chiffrées : elles rendent le coût de la recette partiel (jamais comptées à 0 $). */
export function lignesSansCout(cout: CoutRecette): readonly LigneSansCout[] {
  return cout.lignes.filter((ligne): ligne is LigneSansCout => ligne.cause !== null);
}

/** Nombre de recettes au coût partiel parmi celles affichées. */
export function nombrePartiels(couts: readonly CoutRecette[]): number {
  return couts.filter((cout) => cout.estPartiel).length;
}
