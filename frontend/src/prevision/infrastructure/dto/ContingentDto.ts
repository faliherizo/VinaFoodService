export interface CeduleDto {
  readonly id: string;
  readonly siteId: string;
  readonly joursPresents: number;
  readonly joursAbsents: number;
  readonly premiereArrivee: string;
}

export interface ContingentDto {
  readonly id: string;
  readonly nom: string;
  readonly effectif: number;
  readonly cedules?: readonly CeduleDto[] | null;
}
