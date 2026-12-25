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
  /** Types de site du tenant (module organisation), portée possible d'une règle (VF-90). */
  readonly typesSite: readonly ReferenceMenu[];
}

/** Mets servi dans un repas ; `estActif = false` s'il n'a plus de version active au bottin (nom inconnu). */
export interface MetsServi {
  readonly id: string;
  readonly nom: string | null;
  readonly typePlatId: string | null;
  readonly estActif: boolean;
}

/** Composante substituable servie (VF-89) : rang d'ingrédient (à partir de 1) et denrée servie. */
export interface Substitution {
  readonly rang: number;
  readonly denreeId: string;
}

/** Variante servie d'un mets du repas (VF-89, EF-02) : ses composantes choisies, par rang croissant. */
export interface VarianteServie {
  readonly recetteId: string;
  readonly substitutions: readonly Substitution[];
}

/**
 * Repas composé d'un jour du cycle : ses mets dans l'ordre servi, la variante servie d'un gabarit (aucune : composition prévue) et les
 * mets qu'une recommandation acceptée y a placés (VF-90 : les écarter exige un motif).
 */
export interface RepasCompose {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly choix: readonly MetsServi[];
  readonly variantes: readonly VarianteServie[];
  readonly recommandes: readonly string[];
}

/** Denrée d'un gabarit et son nom (`null` si le catalogue ne la connaît plus). */
export interface DenreeGabarit {
  readonly id: string;
  readonly nom: string | null;
}

/** Composante substituable d'un gabarit : rang, denrée prévue et substituts déclarés. */
export interface ComposanteGabarit {
  readonly rang: number;
  readonly prevue: DenreeGabarit;
  readonly substituts: readonly DenreeGabarit[];
}

/** Gabarit d'un mets (version active) : ses composantes substituables ; ni quantité ni prix. */
export interface GabaritMets {
  readonly recetteId: string;
  readonly version: number;
  readonly composantes: readonly ComposanteGabarit[];
}

/** Stratégie du coût par convive retenue par le tenant (version 0 : jamais fixée), celle appliquée et les stratégies offertes. */
export interface ParametresCout {
  readonly strategie: string;
  readonly version: number;
  readonly appliquee: string;
  readonly strategies: readonly string[];
}

/** Commentaire d'un retour sur une cellule de la grille : le repas d'un jour du cycle (VF-90). */
export interface CommentaireCellule {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly commentaire: string;
}

/**
 * Dernière soumission et décision : sujets des personnes et leur nom affiché (`null` sans compte, VF-90), commentaire général et
 * commentaires par cellule d'un retour, instant des règles figées à l'approbation (`null` : les contrôles lisent les règles actives).
 */
export interface ValidationCycle {
  readonly soumisPar: string | null;
  readonly soumisParNom: string | null;
  readonly soumisLe: string | null;
  readonly decidePar: string | null;
  readonly decideParNom: string | null;
  readonly decideLe: string | null;
  readonly commentaire: string | null;
  readonly commentaires: readonly CommentaireCellule[];
  readonly reglesFigeesLe: string | null;
}

/** Validation d'un cycle jamais soumis. */
export const VALIDATION_VIERGE: ValidationCycle = { soumisPar: null, soumisParNom: null, soumisLe: null, decidePar: null, decideParNom: null,
  decideLe: null, commentaire: null, commentaires: [], reglesFigeesLe: null };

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

/** Règle de composition ; `typeSiteId` : portée (un type de site du tenant), `null` pour tous les sites (VF-90). */
export interface Regle {
  readonly id: string;
  readonly strategie: string;
  readonly parametres: ParametresRegle;
  readonly severite: Severite;
  readonly estActive: boolean;
  readonly typeSiteId: string | null;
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
  /** Vide : la règle vaut pour tous les sites. */
  readonly typeSiteId: string;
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

/** Contrôle d'un cycle à la date des prix ; `reglesFigeesLe` : contrôlé par les règles figées à son approbation (VF-90). */
export interface Controles {
  readonly date: string;
  readonly estBloquant: boolean;
  readonly regles: readonly ResultatRegle[];
  readonly reglesFigeesLe: string | null;
}

/** Pourquoi un plat n'a pas de coût complet. */
export type CauseCout = "SANS_VERSION_ACTIVE" | "VARIANTE_NON_PREVUE" | "COUT_PARTIEL";

/** Choix d'un repas tel qu'il est servi : coût par portion (`null` sans coût), cause d'un coût absent ou partiel, part dans le coût par convive. */
export interface CoutChoix {
  readonly recetteId: string;
  readonly substitutions: readonly Substitution[];
  readonly coutParPortion: number | null;
  readonly estPartiel: boolean;
  readonly cause: CauseCout | null;
  readonly part: number;
}

/** Origine des parts d'un repas : la popularité observée, ou les parts égales (stratégie ou repli). */
export type Ponderation = "POPULARITE" | "PARTS_EGALES";

export interface CoutRepas {
  readonly typeRepasId: string;
  readonly cout: number;
  readonly estPartiel: boolean;
  readonly ponderation: Ponderation;
  readonly choix: readonly CoutChoix[];
}

/** Facteurs du coût par convive (ADR 0104) : stratégie retenue et nombre de repas selon l'origine de leurs parts. */
export interface FacteursCout {
  readonly strategie: string;
  readonly repasParPopularite: number;
  readonly repasPartsEgales: number;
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
  readonly facteurs: FacteursCout;
  readonly cout: number;
  readonly estPartiel: boolean;
  readonly moyenneParJour: number;
  readonly jours: readonly CoutJour[];
  readonly metsIncomplets: readonly string[];
}

/** Remplacement d'un repas (EF-27) ; mets recommandés écartés et nom affiché de l'auteur (`null` sans compte) (VF-90). */
export interface ModificationMenu {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly avant: readonly string[];
  readonly apres: readonly string[];
  readonly variantesAvant: readonly VarianteServie[];
  readonly variantesApres: readonly VarianteServie[];
  readonly recommandesEcartes: readonly string[];
  readonly motif: string | null;
  readonly auteur: string;
  readonly auteurNom: string | null;
  readonly le: string;
}

/** Nouveaux choix d'un repas, dans l'ordre servi, et variantes servies (une variante sans substitution n'est pas envoyée). */
export interface SaisieRepas {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly choix: readonly string[];
  readonly variantes: readonly VarianteServie[];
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
