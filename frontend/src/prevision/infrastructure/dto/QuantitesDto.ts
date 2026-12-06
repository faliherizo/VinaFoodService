import type { FacteurExplicatifDto } from "./PrevisionDto";

/** Réponses de l'API des quantités recommandées (VF-18), telles que reçues ; une liste absente vaut une liste vide. */
export interface FacteurQuantiteDto {
  readonly source: string;
  readonly retenu: boolean;
  readonly valeur: number;
  readonly effet: number;
  readonly observations: number;
}

export interface QuantiteRecommandeeDto {
  readonly portions: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly part: number;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs?: readonly FacteurQuantiteDto[] | null;
}

export interface MetsRecommandeDto {
  readonly recetteId: string;
  readonly nom?: string | null;
  readonly typePlatId?: string | null;
  readonly auMenu: boolean;
  readonly quantite?: QuantiteRecommandeeDto | null;
}

export interface FrequentationRepasDto {
  readonly prevision: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs?: readonly FacteurExplicatifDto[] | null;
}

export interface QuantitesRepasDto {
  readonly strategie: string;
  readonly version: number;
  readonly deduireSurplus: boolean;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly menuPublie: boolean;
  readonly frequentation?: FrequentationRepasDto | null;
  readonly mets?: readonly MetsRecommandeDto[] | null;
}

export interface ParametresQuantitesDto {
  readonly strategie: string;
  readonly fenetreJours: number;
  readonly minimumObservations: number;
  readonly deduireSurplus: boolean;
  readonly version: number;
}
