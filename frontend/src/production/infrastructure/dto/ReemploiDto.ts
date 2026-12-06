/** Réemploi d'un surplus, tel que publié par `GET /api/v1/menu/reemplois` (contrat du module menu, VF-19). */
export interface ReemploiSurplusDto {
  readonly surplusId: string;
  readonly etat: string;
  readonly date?: string | null;
  readonly jourCycle?: number | null;
  readonly typeRepasId?: string | null;
  readonly remplaceId?: string | null;
  readonly congelerAvant?: string | null;
}

export interface ReemploisDuJourDto {
  readonly jour: string;
  readonly cycleId?: string | null;
  readonly reemplois?: readonly ReemploiSurplusDto[] | null;
}
