import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Valeur d'un catalogue du tenant (type de plat, mode de cuisson, ustensile, unité, allergène) : aucune n'est figée (ADR 0005). */
export interface Reference {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

export interface References {
  readonly typesPlat: readonly Reference[];
  readonly modesCuisson: readonly Reference[];
  readonly ustensiles: readonly Reference[];
  readonly unites: readonly Reference[];
  readonly allergenes: readonly Reference[];
  /** Catégories du catalogue : celle d'une composante substituable s'affiche à sa ligne (EF-02). */
  readonly categories: readonly Reference[];
}

export const AUCUNE_REFERENCE: References = { typesPlat: [], modesCuisson: [], ustensiles: [], unites: [], allergenes: [], categories: [] };

/** État d'une recette : une version active sans brouillon, une active et un brouillon proposé, ou aucune version active. */
export const ETATS_RECETTE = ["ACTIVE", "PROPOSEE", "BROUILLON"] as const;

export type EtatRecette = (typeof ETATS_RECETTE)[number];

/** État d'une version : un brouillon devient active, puis remplacée ; une version active ou remplacée ne change plus. */
export type EtatVersion = "BROUILLON" | "ACTIVE" | "REMPLACEE";

/** Présence d'un allergène : contenu, ou traces possibles. */
export type PresenceAllergene = "CONTIENT" | "TRACES";

export interface AllergeneRecette {
  readonly allergeneId: string;
  readonly presence: PresenceAllergene;
}

/** Ligne du bottin : allergènes calculés de la version affichée (l'active, sinon le brouillon). */
export interface RecetteResume {
  readonly id: string;
  readonly nom: string;
  readonly typePlatId: string;
  readonly etat: EtatRecette;
  readonly versionActive: number | null;
  readonly versionBrouillon: number | null;
  readonly portionsBase: number;
  /** La version affichée a au moins une composante substituable (EF-02) : son coût dépend de la variante servie. */
  readonly estGabarit: boolean;
  readonly allergenes: readonly AllergeneRecette[];
}

/** Jalons d'une version (instants ISO 8601). */
export interface JalonsVersion {
  readonly numero: number;
  readonly etat: EtatVersion;
  readonly creeeLe: string;
  readonly activeeLe: string | null;
  readonly remplaceeLe: string | null;
}

/** Recette lue avec sa version d'agrégat, exigée pour toute écriture (ADR 0040). */
export interface Recette {
  readonly id: string;
  readonly nom: string;
  readonly typePlatId: string;
  readonly etat: EtatRecette;
  readonly versionActive: number | null;
  readonly versionBrouillon: number | null;
  readonly version: number;
  readonly versions: readonly JalonsVersion[];
}

export interface Quantite {
  readonly valeur: number;
  readonly uniteId: string;
}

/**
 * Choix possible d'une composante substituable (EF-02) : la denrée prévue ou l'un de ses substituts, sa quantité pour les portions
 * de base et ses allergènes au catalogue ; `nom` et `code` sont absents si la denrée n'est plus au catalogue.
 */
export interface Composante {
  readonly denreeId: string;
  readonly code: string | null;
  readonly nom: string | null;
  readonly quantite: Quantite;
  readonly allergenes: readonly AllergeneRecette[];
  readonly estPrevue: boolean;
  readonly estRetenue: boolean;
}

/**
 * Ingrédient mis à l'échelle : quantité à produire dans l'unité de la recette et, si une conversion existe, dans l'unité principale.
 * La ligne porte la denrée retenue ; une composante substituable liste ses choix, la denrée prévue d'abord (vide sinon).
 */
export interface IngredientVersion {
  readonly rang: number;
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly categorieId: string | null;
  readonly quantite: number;
  readonly uniteId: string;
  readonly precision: string | null;
  readonly quantiteAProduire: number;
  readonly enUnitePrincipale: Quantite | null;
  readonly conversionAbsente: boolean;
  readonly composantes: readonly Composante[];
}

/** Choix des composantes d'une lecture : rang de l'ingrédient (à partir de 1) → denrée retenue ; vide : la recette prévue. */
export type Substitutions = Readonly<Record<number, string>>;

export const AUCUNE_SUBSTITUTION: Substitutions = {};

/** Allergène calculé à la lecture, avec les denrées qui l'apportent. */
export interface AllergeneCalcule extends AllergeneRecette {
  readonly denrees: readonly string[];
}

export interface UstensileService {
  readonly ustensileId: string;
  readonly nombre: number;
}

export interface Echelle {
  readonly portions: number;
  readonly facteur: number;
}

/** Contenu d'une version, lu pour un nombre de portions à produire. */
export interface VersionRecette extends JalonsVersion {
  readonly portionsBase: number;
  readonly portion: Quantite | null;
  readonly pertePreparation: number;
  readonly perteCuisson: number;
  readonly rendement: number;
  readonly modeCuissonId: string | null;
  readonly tempsPreparation: number | null;
  readonly tempsCuisson: number | null;
  readonly temperatureCuisson: number | null;
  readonly consigneMaintien: string | null;
  readonly temperatureMaintien: number | null;
  readonly dureeMaintien: number | null;
  readonly echelle: Echelle;
  /** Au moins une composante substituable (EF-02). */
  readonly estGabarit: boolean;
  readonly ingredients: readonly IngredientVersion[];
  readonly etapes: readonly string[];
  readonly ustensiles: readonly UstensileService[];
  readonly allergenes: readonly AllergeneCalcule[];
}

/** Filtres du bottin, appliqués par le serveur ; une valeur vide : aucun filtre. */
export interface FiltresBottin {
  readonly recherche: string;
  readonly typePlatId: string;
  readonly allergeneExcluId: string;
  readonly etat: EtatRecette | "";
}

export const AUCUN_FILTRE: FiltresBottin = { recherche: "", typePlatId: "", allergeneExcluId: "", etat: "" };

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Saisie telle que tapée : le serveur valide le nom, le type de plat et les portions (erreurs par champ). */
export interface NouvelleRecette {
  readonly nom: string;
  readonly typePlatId: string;
  readonly portionsBase: string;
}

export interface FicheRecette {
  readonly nom: string;
  readonly typePlatId: string;
}

/** Denrée active proposée pour un ingrédient, avec les unités qu'elle sait convertir (unité principale comprise). */
export interface DenreeProposee {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly unites: readonly string[];
}

/** Substitut saisi d'une composante (EF-02) : une denrée de la même catégorie, sa quantité et son unité. */
export interface SaisieSubstitut {
  readonly denreeId: string;
  readonly quantite: string;
  readonly uniteId: string;
}

export interface SaisieIngredient {
  readonly denreeId: string;
  readonly quantite: string;
  readonly uniteId: string;
  readonly precision: string;
  readonly substituts: readonly SaisieSubstitut[];
}

export interface SaisieUstensile {
  readonly ustensileId: string;
  readonly nombre: string;
}

/** Contenu du brouillon tel que saisi ; un champ facultatif vide n'est pas envoyé (`null`). */
export interface SaisieBrouillon {
  readonly portionsBase: string;
  readonly portion: string;
  readonly portionUniteId: string;
  readonly pertePreparation: string;
  readonly perteCuisson: string;
  readonly modeCuissonId: string;
  readonly tempsPreparation: string;
  readonly tempsCuisson: string;
  readonly temperatureCuisson: string;
  readonly consigneMaintien: string;
  readonly temperatureMaintien: string;
  readonly dureeMaintien: string;
  readonly ingredients: readonly SaisieIngredient[];
  readonly etapes: readonly string[];
  readonly ustensiles: readonly SaisieUstensile[];
}

/** Denrée choisie pour une ligne : son nom et son code s'affichent, son identifiant s'envoie. */
export interface DenreeChoisie {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/**
 * Ligne d'ingrédient du formulaire. `cle` est stable (une ligne déplacée garde sa saisie) ; `unites` : unités que la denrée sait
 * convertir, `null` tant qu'elles ne sont pas connues (ligne reprise de la version lue).
 */
export interface LigneIngredient extends LigneSubstitut {
  readonly precision: string;
  /** Substituts de la composante (EF-02) ; vide : une denrée fixe. */
  readonly substituts: readonly LigneSubstitut[];
}

/** Substitut d'une ligne d'ingrédient du formulaire, mêmes règles de clé et d'unités que la ligne. */
export interface LigneSubstitut {
  readonly cle: string;
  readonly denree: DenreeChoisie | null;
  readonly unites: readonly string[] | null;
  readonly quantite: string;
  readonly uniteId: string;
}

export interface LigneEtape {
  readonly cle: string;
  readonly texte: string;
}

export interface LigneUstensile {
  readonly cle: string;
  readonly ustensileId: string;
  readonly nombre: string;
}
