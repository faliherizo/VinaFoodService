/** Taille d'une page de liste dans toute l'interface : au-delà de dix éléments, une liste est paginée (normes §5). */
export const TAILLE_PAGE = 10;

/** Page `page` (à partir de 1, ramenée dans les bornes) d'une liste déjà filtrée, et nombre de pages (au moins une). */
export function decouper<T>(elements: readonly T[], page: number, taille: number = TAILLE_PAGE):
{ readonly visibles: readonly T[]; readonly page: number; readonly totalPages: number } {
  const totalPages = Math.max(1, Math.ceil(elements.length / taille));
  const courante = Math.min(Math.max(page, 1), totalPages);
  return { visibles: elements.slice((courante - 1) * taille, courante * taille), page: courante, totalPages };
}

/** Le texte contient-il le filtre, sans égard à la casse ni aux accents ? Un filtre vide retient tout. */
export function correspond(texte: string, filtre: string): boolean {
  const normaliser = (valeur: string) => valeur.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLocaleLowerCase();
  return normaliser(texte).includes(normaliser(filtre.trim()));
}
