import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/**
 * Valeur d'un catalogue que le tenant a désigné (catégories, unités, allergènes : ADR 0005). Les valeurs retirées restent lues,
 * puisqu'une denrée peut en citer une ; seules celles en vigueur se proposent dans les listes de choix.
 */
export interface Reference {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

/** Organisation partenaire de nature fournisseur (VF-01b). */
export interface Fournisseur {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface References {
  readonly categories: readonly Reference[];
  readonly unites: readonly Reference[];
  readonly allergenes: readonly Reference[];
  readonly fournisseurs: readonly Fournisseur[];
}

/** Présence d'un allergène : contenu, ou traces possibles (« peut contenir »). */
export type PresenceAllergene = "CONTIENT" | "TRACES";

export interface AllergeneDenree {
  readonly allergeneId: string;
  readonly presence: PresenceAllergene;
}

/** Denrée telle que listée au catalogue. */
export interface DenreeResume {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly categorieId: string;
  readonly unitePrincipaleId: string;
  readonly nombreFournisseurs: number;
  readonly allergenes: readonly AllergeneDenree[];
  readonly estActive: boolean;
}

/** Nutriments du tableau de la valeur nutritive, dans son ordre d'affichage (base nord-américaine, EF-30). */
export const NUTRIMENTS = ["ENERGIE", "LIPIDES", "LIPIDES_SATURES", "LIPIDES_TRANS", "CHOLESTEROL", "SODIUM", "GLUCIDES", "FIBRES",
  "SUCRES", "PROTEINES", "POTASSIUM", "CALCIUM", "FER"] as const;

export type Nutriment = (typeof NUTRIMENTS)[number];

/** Unité de mesure de chaque nutriment, fixée par le tableau de la valeur nutritive. */
export const UNITE_NUTRIMENT: Readonly<Record<Nutriment, "KCAL" | "G" | "MG">> = {
  ENERGIE: "KCAL", LIPIDES: "G", LIPIDES_SATURES: "G", LIPIDES_TRANS: "G", CHOLESTEROL: "MG", SODIUM: "MG", GLUCIDES: "G",
  FIBRES: "G", SUCRES: "G", PROTEINES: "G", POTASSIUM: "MG", CALCIUM: "MG", FER: "MG",
};

export type BaseNutritive = "CENT_GRAMMES" | "PORTION";

export interface ValeurNutriment {
  readonly nutriment: string;
  readonly quantite: number;
  readonly unite: string;
  /** `null` : aucune valeur quotidienne de référence pour ce nutriment. */
  readonly pourcentageValeurQuotidienne: number | null;
}

export interface ValeursNutritives {
  readonly base: BaseNutritive;
  readonly portion: { readonly valeur: number; readonly uniteId: string } | null;
  readonly source: string | null;
  /** Référence des valeurs quotidiennes appliquée par le serveur (ex. « SANTE_CANADA »). */
  readonly reference: string;
  readonly nutriments: readonly ValeurNutriment[];
}

/** « 1 unité = facteur × unité principale » (ADR 0103). */
export interface Conversion {
  readonly uniteId: string;
  readonly facteur: number;
}

/** Article d'un fournisseur : `facteur` unités principales par unité de commande. */
export interface Article {
  readonly id: string;
  readonly fournisseurId: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly uniteCommandeId: string;
  readonly facteur: number;
  readonly estActif: boolean;
}

/** Fiche d'une denrée ; `version` : version lue, renvoyée à chaque modification (ADR 0040). */
export interface Denree extends Omit<DenreeResume, "nombreFournisseurs"> {
  readonly version: number;
  readonly valeursNutritives: ValeursNutritives | null;
  readonly conversions: readonly Conversion[];
  readonly articles: readonly Article[];
}

/** Filtres de la liste, appliqués par le serveur ; une chaîne vide n'en pose aucun. */
export interface FiltresCatalogue {
  readonly recherche: string;
  readonly categorieId: string;
  readonly allergeneId: string;
  readonly inclureRetirees: boolean;
}

export const AUCUN_FILTRE: FiltresCatalogue = { recherche: "", categorieId: "", allergeneId: "", inclureRetirees: false };

/** Page d'une liste paginée côté serveur ; `total` : nombre de résultats annoncé. */
export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Saisies, en texte jusqu'à l'envoi : le serveur nomme le champ à corriger. */
export interface NouvelleDenree {
  readonly code: string;
  readonly nom: string;
  readonly categorieId: string;
  readonly unitePrincipaleId: string;
}

export interface ModificationDenree {
  readonly code: string;
  readonly nom: string;
  readonly categorieId: string;
  readonly allergenes: readonly AllergeneDenree[];
}

export interface SaisieValeursNutritives {
  readonly base: string;
  readonly portionValeur: string;
  readonly portionUniteId: string;
  readonly source: string;
  readonly nutriments: readonly { readonly nutriment: string; readonly quantite: string }[];
}

export interface SaisieConversion {
  readonly uniteId: string;
  readonly facteur: string;
}

export interface NouvelArticle {
  readonly fournisseurId: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly uniteCommandeId: string;
  readonly facteur: string;
}
