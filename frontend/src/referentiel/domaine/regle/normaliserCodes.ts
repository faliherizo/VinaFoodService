/** Code de catalogue : minuscules (ex. « classe-antibiotique »), sans espaces de bord. */
export function normaliserCodeCatalogue(saisie: string): string {
  return saisie.trim().toLowerCase();
}

/** Code de valeur ou de système source : majuscules (ex. « SARM », « SIL-P »), sans espaces de bord. */
export function normaliserCodeMajuscule(saisie: string): string {
  return saisie.trim().toUpperCase();
}
