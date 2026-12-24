import type { CoutRecette } from "../modele/Cout";

/** Montant écrit dans la devise de tenue du tenant, selon la langue de l'interface. */
export function formaterMontant(montant: number, devise: string, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "currency", currency: devise }).format(montant);
}

/** Ingrédients qui manquent au coût (sans prix ou sans conversion), écrits par leur nom ; une denrée inconnue garde son rang. */
export function ingredientsManquants(cout: CoutRecette, inconnue: (rang: number) => string): readonly string[] {
  return cout.lignes.filter((ligne) => ligne.cout === null).map((ligne) => ligne.denree ?? inconnue(ligne.rang));
}

/** Coûts d'une page indexés par recette : une recette absente n'a pas de version active. */
export function coutsParRecette(couts: readonly CoutRecette[]): ReadonlyMap<string, CoutRecette> {
  return new Map(couts.map((cout) => [cout.recetteId, cout]));
}
