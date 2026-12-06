import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { FacteurQuantite } from "../modele/Quantites";
import { formaterPourcentage } from "./popularite";

/** Stratégies de quantités offertes par le logiciel (ADR 0104, 0138) : des codes, jamais des données du tenant. */
export const STRATEGIES_QUANTITES: readonly string[] = ["consommation-observee", "parts-prevues"];

/** Valeur lisible d'un facteur de quantité selon sa source : un pourcentage, des portions par convive ou un nombre. */
export function valeurFacteurQuantite(facteur: FacteurQuantite, langue: string): string {
  if (facteur.source === "POPULARITE") return formaterPourcentage(facteur.valeur, langue);
  if (facteur.source === "CONSOMMATION") {
    return new Intl.NumberFormat(langue, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(facteur.valeur);
  }
  return formaterNombre(facteur.valeur, langue);
}

/** Somme des effets : la quantité qu'ils expliquent (ADR 0104). */
export function sommeEffets(facteurs: readonly FacteurQuantite[]): number {
  return facteurs.reduce((somme, facteur) => somme + facteur.effet, 0);
}
