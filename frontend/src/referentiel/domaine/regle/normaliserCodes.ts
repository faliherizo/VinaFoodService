/** Code de catalogue : minuscules (ex. « famille-aliments »), sans espaces de bord. */
export function normaliserCodeCatalogue(saisie: string): string {
  return saisie.trim().toLowerCase();
}

/** Code de valeur ou de système source : majuscules (ex. « ARACH », « FOURN-A »), sans espaces de bord. */
export function normaliserCodeMajuscule(saisie: string): string {
  return saisie.trim().toUpperCase();
}
