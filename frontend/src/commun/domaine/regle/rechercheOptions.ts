/** Texte comparable : minuscules, sans accents ni espaces superflus (« Cafétéria » se trouve en tapant « cafeteria »). */
function normaliser(texte: string): string {
  return texte.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLocaleLowerCase("fr-CA").trim();
}

/** Seuil à partir duquel une liste de cases propose un champ de recherche (VM-14b, VM-15b). */
export const SEUIL_RECHERCHE = 8;

/** Le libellé contient-il chaque mot saisi, dans n'importe quel ordre ? Une saisie vide garde tout. */
export function correspondALaRecherche(libelle: string, saisie: string): boolean {
  const cible = normaliser(libelle);
  return normaliser(saisie).split(/\s+/).filter((mot) => mot !== "").every((mot) => cible.includes(mot));
}
