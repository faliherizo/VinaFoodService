import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Valeur d'un référentiel du tenant vue du menu (type de repas, famille d'aliments, type de plat) ; seules celles en vigueur se choisissent. */
export interface ReferenceMenu {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

/** Référentiels de la composition ; une liste est vide si le tenant n'a pas désigné son catalogue. */
export interface ReferencesMenu {
  readonly typesRepas: readonly ReferenceMenu[];
  readonly familles: readonly ReferenceMenu[];
  readonly typesPlat: readonly ReferenceMenu[];
}

/** Mets servi dans un repas ; `estActif = false` s'il n'a plus de version active au bottin (nom inconnu). */
export interface MetsServi {
  readonly id: string;
  readonly nom: string | null;
  readonly typePlatId: string | null;
  readonly estActif: boolean;
}

/** Repas composé d'un jour du cycle : ses mets dans l'ordre servi. */
export interface RepasCompose {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly choix: readonly MetsServi[];
}

/** Dernière soumission et décision (sujets des personnes), commentaire d'un retour. */
export interface ValidationCycle {
  readonly soumisPar: string | null;
  readonly soumisLe: string | null;
  readonly decidePar: string | null;
  readonly decideLe: string | null;
  readonly commentaire: string | null;
}

/** Validation d'un cycle jamais soumis. */
export const VALIDATION_VIERGE: ValidationCycle = { soumisPar: null, soumisLe: null, decidePar: null, decideLe: null, commentaire: null };

/** Mets du bottin, ses familles d'aliments et la version de ce classement (0 : jamais classé). */
export interface MetsClasse {
  readonly id: string;
  readonly nom: string;
  readonly typePlatId: string | null;
  readonly familles: readonly string[];
  readonly version: number;
}

/** Paramètre qu'une stratégie lit dans une règle. */
export type Parametre = "FAMILLES" | "ACCORDS" | "SEUIL" | "TYPES_REPAS" | "TYPES_PLAT";

/** Stratégie de composition offerte par le logiciel. */
export interface Strategie {
  readonly code: string;
  readonly parametres: readonly Parametre[];
  readonly parametresExiges: readonly Parametre[];
  readonly seuilMinimum: number | null;
  readonly seuilMaximum: number | null;
}

export type Severite = "BLOQUANTE" | "AVERTISSEMENT";

/** Accord proscrit entre deux familles d'aliments. */
export interface Accord {
  readonly premiere: string;
  readonly seconde: string;
}

/** Paramètres d'une règle : données du tenant. */
export interface ParametresRegle {
  readonly familles: readonly string[];
  readonly accords: readonly Accord[];
  readonly seuil: number | null;
  readonly typesRepas: readonly string[];
  readonly typesPlat: readonly string[];
}

export interface Regle {
  readonly id: string;
  readonly strategie: string;
  readonly parametres: ParametresRegle;
  readonly severite: Severite;
  readonly estActive: boolean;
  readonly version: number;
}

/** Saisie d'une règle ; le seuil reste un texte jusqu'à l'envoi (le serveur juge ses bornes). */
export interface SaisieRegle {
  readonly strategie: string;
  readonly familles: readonly string[];
  readonly accords: readonly Accord[];
  readonly seuil: string;
  readonly typesRepas: readonly string[];
  readonly typesPlat: readonly string[];
  readonly severite: Severite;
  readonly estActive: boolean;
}

/** Facteur d'une violation, publié par la stratégie (ADR 0104). */
export interface Facteur {
  readonly code: string;
  readonly valeur: string;
}

export interface Violation {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly mets: readonly string[];
  readonly facteurs: readonly Facteur[];
}

export interface ResultatRegle {
  readonly regleId: string;
  readonly strategie: string;
  readonly severite: Severite;
  /** `STRATEGIE_INDISPONIBLE` : la stratégie n'est plus offerte, la règle n'est pas évaluée (bloquante, elle bloque la soumission). */
  readonly statut: StatutRegle;
  readonly violations: readonly Violation[];
  /** Facteurs de la règle entière, publiés même sans violation (ex. mets non classés de l'équilibre de coût). */
  readonly facteurs: readonly Facteur[];
}

export type StatutRegle = "CONFORME" | "NON_CONFORME" | "STRATEGIE_INDISPONIBLE";

/** Contrôle d'un cycle à la date des prix. */
export interface Controles {
  readonly date: string;
  readonly estBloquant: boolean;
  readonly regles: readonly ResultatRegle[];
}

export interface CoutRepas {
  readonly typeRepasId: string;
  readonly cout: number;
  readonly estPartiel: boolean;
}

export interface CoutJour {
  readonly jour: number;
  readonly cout: number;
  readonly estPartiel: boolean;
  readonly repas: readonly CoutRepas[];
}

/** Coût prévisionnel par convive ; un montant partiel est un minimum. */
export interface CoutPrevisionnel {
  readonly date: string;
  readonly regle: string;
  readonly cout: number;
  readonly estPartiel: boolean;
  readonly moyenneParJour: number;
  readonly jours: readonly CoutJour[];
  readonly metsIncomplets: readonly string[];
}

/** Remplacement d'un repas (EF-27). */
export interface ModificationMenu {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly avant: readonly string[];
  readonly apres: readonly string[];
  readonly motif: string | null;
  readonly auteur: string;
  readonly le: string;
}

/** Nouveaux choix d'un repas, dans l'ordre servi. */
export interface SaisieRepas {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly choix: readonly string[];
  readonly motif: string;
}

/** Critère d'une popularité prévue, publié par la prévision comme facteur (ADR 0104) ; `retenu` dit s'il a filtré. */
export type SourcePopularite = "AUTRES_CHOIX" | "SITE" | "SAISON" | "CONTINGENT" | "CEDULE" | "HISTORIQUE" | "OBSERVATIONS"
  | "EXCLUSIONS";

export interface FacteurPopularite {
  readonly source: SourcePopularite;
  readonly retenu: boolean;
  readonly valeurs: readonly string[];
}

/** Popularité prévue d'un mets du repas, en pourcentage ; `null` si son type est inconnu ou si le repas n'est pas estimé. */
export interface PopulariteMets {
  readonly recetteId: string;
  readonly typePlatId: string | null;
  readonly popularite: number | null;
}

/** Popularité prévue d'un repas composé du cycle (EF-24), à sa prochaine date de service. */
export interface PopulariteRepas {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly dateReference: string;
  readonly estimee: boolean;
  readonly repli: boolean;
  readonly observations: number;
  readonly mets: readonly PopulariteMets[];
  readonly facteurs: readonly FacteurPopularite[];
}

/** Popularités prévues des repas composés du cycle, à partir d'une date ; un repas sans mets typé est absent. */
export interface PopularitesCycle {
  readonly date: string;
  readonly repas: readonly PopulariteRepas[];
}
