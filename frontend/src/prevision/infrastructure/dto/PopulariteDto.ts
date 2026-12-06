import type { TypePrevisionDto } from "./PrevisionDto";

/** Réponses de l'API de popularité (VF-17), telles que reçues ; une liste absente vaut une liste vide. */
export interface FacteurPopulariteDto {
  readonly source: string;
  readonly retenu: boolean;
  readonly valeurs?: readonly string[] | null;
}

export interface PartPopulariteDto {
  readonly typePlatId: string;
  readonly pourcentage: number;
  readonly minimum: number;
  readonly maximum: number;
}

export interface PopulariteDto {
  readonly jour: string;
  readonly typeRepasId: string;
  readonly typesPlat?: readonly string[] | null;
  readonly strategie: string;
  readonly estimee: boolean;
  readonly repli: boolean;
  readonly observations: number;
  readonly parts?: readonly PartPopulariteDto[] | null;
  readonly facteurs?: readonly FacteurPopulariteDto[] | null;
}

export interface PopulariteSiteDto {
  readonly strategie: string;
  readonly version: number;
  readonly typesPlatDesignes: boolean;
  readonly typesPlat?: readonly TypePrevisionDto[] | null;
  readonly configurations?: readonly { readonly typesPlat?: readonly string[] | null; readonly observations: number }[] | null;
  readonly popularite?: PopulariteDto | null;
}

export interface ParametresPopulariteDto {
  readonly strategie: string;
  readonly fenetreJours: number;
  readonly ecartSaisonJours: number;
  readonly minimumObservations: number;
  readonly version: number;
}
