/** Réponses de l'API de prévision des présences (VF-16), telles que reçues. */
export interface TypePrevisionDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}

export interface TypesPrevisionDto {
  readonly repas?: readonly TypePrevisionDto[];
  readonly travaux?: readonly TypePrevisionDto[];
  readonly evenements?: readonly TypePrevisionDto[];
}

export interface FacteurExplicatifDto {
  readonly source: string;
  readonly typeId?: string | null;
  readonly detail: string;
  readonly valeur: number;
  readonly effet: number;
}

export interface LignePrevisionDto {
  readonly jour: string;
  readonly typeRepasId: string;
  readonly prevu: number;
  readonly prevision: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly reel?: number | null;
  readonly ecart?: number | null;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs?: readonly FacteurExplicatifDto[];
}

export interface PrevisionPresencesDto {
  readonly strategie: string;
  readonly version: number;
  readonly typesRepasDesignes: boolean;
  readonly lignes?: readonly LignePrevisionDto[];
}

export interface FacteurDto {
  readonly id: string;
  readonly siteId: string;
  readonly nature: string;
  readonly typeId: string;
  readonly du: string;
  readonly au: string;
  readonly effetPourcentage: number;
  readonly description: string;
}

export interface ParametresPrevisionDto {
  readonly strategie: string;
  readonly fenetreJours: number;
  readonly minimumObservations: number;
  readonly version: number;
}
