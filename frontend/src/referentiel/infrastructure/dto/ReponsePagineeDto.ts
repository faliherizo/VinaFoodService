/** Forme commune des collections paginées de l'API : `{elements, page, taille, total, totalPages}`. */
export interface ReponsePagineeDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}
