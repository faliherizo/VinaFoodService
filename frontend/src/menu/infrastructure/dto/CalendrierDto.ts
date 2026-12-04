export interface CalageDto {
  readonly sejourLePlusLong?: number | null;
  readonly dureeProposee?: number | null;
  readonly rotations?: readonly { readonly contingentId: string; readonly nom: string; readonly joursPresents: number;
    readonly joursAbsents: number }[] | null;
}

export interface JourCalendrierDto {
  readonly date: string;
  readonly jourCycle?: number | null;
  readonly journeeThematiqueId?: string | null;
  readonly contingents?: readonly { readonly id: string; readonly nom: string; readonly effectif: number }[] | null;
  readonly effectifPrevu: number;
}

export interface CalendrierDto {
  readonly jours: readonly JourCalendrierDto[];
}

export interface JourneeThematiqueDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}

/** Champs lus de `GET /api/v1/installations` ; les autres sont ignorés. */
export interface SiteDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly estActive: boolean;
}
