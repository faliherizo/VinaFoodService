/** Quantité selon la langue, au millième au plus (« 7 400 », « 0,888 ») : le serveur a déjà arrondi une seule fois (ADR 0113). */
export function formaterQuantite(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { maximumFractionDigits: 3 }).format(valeur);
}

/** Facteur de mise à l'échelle, à 4 décimales au plus (« 14,8 », « 2,96 »). */
export function formaterFacteur(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { maximumFractionDigits: 4 }).format(valeur);
}

/** Pourcentage ou mesure décimale (perte, rendement, température), à 2 décimales au plus (« 85,5 »). */
export function formaterDecimal(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { maximumFractionDigits: 2 }).format(valeur);
}
