import type { EtatCycle } from "./Cycle";
import type { FacteurRecommandation } from "./Recommandation";

/** Natures de variation d'un scénario (ADR 0151), codes stables traduits par le client. */
export const NATURES_VARIATION = ["presences", "remplacement", "prix", "part"] as const;
export type NatureVariation = (typeof NATURES_VARIATION)[number];

export const MODES_VARIATION = ["ABSOLU", "POURCENTAGE"] as const;
export type ModeVariation = (typeof MODES_VARIATION)[number];

/**
 * Variation saisie dans le formulaire, champs en texte (vide : absent) ; seuls les champs de sa nature sont envoyés :
 * présences (mode, valeur, contingent — vide : tout le site), remplacement (mets remplacé, mets proposé), prix (denrée, pourcentage),
 * part (mets, pourcentage).
 */
export interface SaisieVariation {
  readonly cle: string;
  readonly nature: NatureVariation;
  readonly mode: ModeVariation;
  readonly valeur: string;
  readonly contingentId: string;
  readonly remplaceId: string;
  readonly proposeId: string;
  readonly denreeId: string;
  readonly metsId: string;
}

/** Demande de simulation : cycle, jour de départ (vide : aujourd'hui), horizon en jours (vide : 14) et variations, dans l'ordre. */
export interface DemandeSimulation {
  readonly cycleId: string;
  readonly date: string;
  readonly horizonJours: string;
  readonly variations: readonly SaisieVariation[];
}

/** Effet d'une variation sur un indicateur (attribution séquentielle : la somme des effets fait l'écart). */
export interface EffetVariation {
  readonly rang: number;
  readonly nature: string;
  readonly effet: number;
}

/** Indicateur comparé : référence (cycle actuel), scénario, écart et effet de chaque variation. */
export interface IndicateurSimule {
  readonly code: string;
  readonly reference: number;
  readonly scenario: number;
  readonly ecart: number;
  readonly effets: readonly EffetVariation[];
}

/** Portions d'un mets dans la référence et dans le scénario ; nom absent si le coût de revient ne le connaît pas. */
export interface MetsSimule {
  readonly recetteId: string;
  readonly nom: string | null;
  readonly reference: number;
  readonly scenario: number;
}

/** Besoin d'une denrée face au stock théorique, et achat qui en découle, dans la référence et dans le scénario. */
export interface DenreeSimulee {
  readonly denreeId: string;
  readonly nom: string | null;
  readonly stock: number;
  readonly besoinReference: number;
  readonly besoinScenario: number;
  readonly achatReference: number;
  readonly achatScenario: number;
}

/** Variation appliquée, avec le nombre de repas qu'elle a changés. */
export interface VariationSimulee {
  readonly rang: number;
  readonly nature: string;
  readonly repasTouches: number;
  readonly mode: string | null;
  readonly valeur: number | null;
  readonly contingentId: string | null;
  readonly remplaceId: string | null;
  readonly proposeId: string | null;
  readonly denreeId: string | null;
  readonly metsId: string | null;
}

/** Scénario enregistré : sa définition, son auteur et son instant ; ses résultats se recalculent à la lecture. */
export interface ScenarioResume {
  readonly id: string;
  readonly nom: string;
  readonly du: string;
  readonly jours: number;
  readonly variations: number;
  readonly creePar: string;
  readonly creeLe: string;
}

/** Coûts ou achats incomplets (ingrédient sans prix ni quantité), dans la référence ou le scénario. */
export interface PartielsSimulation {
  readonly coutReference: boolean;
  readonly coutScenario: boolean;
  readonly achatsReference: boolean;
  readonly achatsScenario: boolean;
}

/**
 * Simulation d'un scénario sur la version lue d'un cycle (EF-28 ; ADR 0104, 0151), calculée à `calculeLe` ; sans `cout.lire`, les
 * indicateurs en montant sont absents (`montantsVisibles` faux).
 */
export interface Simulation {
  readonly cycleId: string;
  readonly version: number;
  readonly etat: EtatCycle;
  readonly modifiable: boolean;
  readonly du: string;
  readonly au: string;
  readonly jours: number;
  readonly calculeLe: string;
  readonly montantsVisibles: boolean;
  readonly partiels: PartielsSimulation;
  readonly scenario: ScenarioResume | null;
  readonly indicateurs: readonly IndicateurSimule[];
  readonly mets: readonly MetsSimule[];
  readonly denrees: readonly DenreeSimulee[];
  readonly variations: readonly VariationSimulee[];
  readonly facteurs: readonly FacteurRecommandation[];
  /** Contingents présents sur la période (VF-42) : ceux dont une variation des présences peut porter sur eux seuls. */
  readonly contingents: readonly ContingentSimule[];
}

/** Contingent présent sur la période simulée. */
export interface ContingentSimule {
  readonly id: string;
  readonly nom: string;
}

/** Deux ou trois scénarios de la même période, recalculés côte à côte. */
export interface ComparaisonScenarios {
  readonly simulations: readonly Simulation[];
}

/** Scénario à enregistrer : son nom et sa demande. */
export interface NouveauScenario {
  readonly nom: string;
  readonly demande: DemandeSimulation;
}
