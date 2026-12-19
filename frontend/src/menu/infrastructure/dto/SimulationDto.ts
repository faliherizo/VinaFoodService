import type { FacteurRecommandationDto } from "./RecommandationDto";

/** Variation envoyée : seuls les champs de sa nature sont renseignés, les autres nuls. */
export interface VariationSimulationDto {
  readonly nature: string;
  readonly jour: number | null;
  readonly typeRepasId: string | null;
  readonly remplaceId: string | null;
  readonly proposeId: string | null;
  readonly mode: string | null;
  readonly valeur: number | null;
  readonly contingentId: string | null;
  readonly denreeId: string | null;
  readonly metsId: string | null;
}

/** Corps de `POST …/simulations/calcul`. */
export interface DemandeSimulationDto {
  readonly date: string | null;
  readonly horizonJours: number | null;
  readonly variations: readonly VariationSimulationDto[];
}

/** Corps de `POST …/simulations`. */
export interface DemandeScenarioDto extends DemandeSimulationDto {
  readonly nom: string;
}

export interface EffetVariationDto {
  readonly rang: number;
  readonly nature: string;
  readonly effet: number;
}

export interface IndicateurSimuleDto {
  readonly code: string;
  readonly reference: number;
  readonly scenario: number;
  readonly ecart: number;
  readonly effets?: readonly EffetVariationDto[] | null;
}

export interface MetsSimuleDto {
  readonly recetteId: string;
  readonly nom?: string | null;
  readonly reference: number;
  readonly scenario: number;
}

export interface DenreeSimuleeDto {
  readonly denreeId: string;
  readonly nom?: string | null;
  readonly stock: number;
  readonly besoinReference: number;
  readonly besoinScenario: number;
  readonly achatReference: number;
  readonly achatScenario: number;
}

export interface VariationSimuleeDto {
  readonly rang: number;
  readonly nature: string;
  readonly repasTouches: number;
  readonly mode?: string | null;
  readonly valeur?: number | null;
  readonly contingentId?: string | null;
  readonly remplaceId?: string | null;
  readonly proposeId?: string | null;
  readonly denreeId?: string | null;
  readonly metsId?: string | null;
}

export interface ContingentSimuleDto {
  readonly id: string;
  readonly nom: string;
}

export interface ScenarioResumeDto {
  readonly id: string;
  readonly nom: string;
  readonly du: string;
  readonly jours: number;
  readonly variations: number;
  readonly creePar: string;
  readonly creeLe: string;
}

export interface PartielsSimulationDto {
  readonly coutReference: boolean;
  readonly coutScenario: boolean;
  readonly achatsReference: boolean;
  readonly achatsScenario: boolean;
}

/** Réponse d'une simulation ; les listes absentes valent des listes vides, le scénario absent une simulation libre. */
export interface SimulationDto {
  readonly cycleId: string;
  readonly version: number;
  readonly etat: string;
  readonly modifiable: boolean;
  readonly du: string;
  readonly au: string;
  readonly jours: number;
  readonly calculeLe: string;
  readonly montantsVisibles: boolean;
  readonly partiels: PartielsSimulationDto;
  readonly scenario?: ScenarioResumeDto | null;
  readonly indicateurs?: readonly IndicateurSimuleDto[] | null;
  readonly mets?: readonly MetsSimuleDto[] | null;
  readonly denrees?: readonly DenreeSimuleeDto[] | null;
  readonly variations?: readonly VariationSimuleeDto[] | null;
  readonly facteurs?: readonly FacteurRecommandationDto[] | null;
  readonly contingents?: readonly ContingentSimuleDto[] | null;
}

export interface ComparaisonScenariosDto {
  readonly simulations?: readonly SimulationDto[] | null;
}

export interface ScenarioAppliqueDto {
  readonly version: number;
}
