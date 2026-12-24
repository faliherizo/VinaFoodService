import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Site d'exploitation du tenant ; le serveur ne rend que ceux de la portée de l'utilisatrice. */
export interface Site {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Valeur d'un catalogue du tenant (type de plat, unité) : aucune n'est figée (ADR 0005). */
export interface Reference {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
}

export interface ReferencesCout {
  readonly typesPlat: readonly Reference[];
  readonly unites: readonly Reference[];
}

/** Fournisseur d'un contrat qui dessert le site à la date ; nom vide si l'organisation ne le connaît plus. */
export interface FournisseurSite {
  readonly id: string;
  readonly nom: string;
}

/** Intervalle du coût par portion (EF-12) : sous la borne basse, entre les bornes (incluses), au-dessus de la borne haute. */
export const INTERVALLES = ["MOINS_CHER", "NEUTRE", "PLUS_CHER"] as const;

export type IntervalleCout = (typeof INTERVALLES)[number];

/** Raison pour laquelle une ligne n'est pas chiffrée : aucune offre au site à la date, ou unité inconvertible. */
export type CauseSansCout = "SANS_PRIX" | "SANS_CONVERSION";

/** Offre retenue pour une ligne : la moins chère par unité principale chez les fournisseurs du site (EF-10). */
export interface OffreRetenue {
  readonly fournisseur: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly prix: number;
  readonly coutUnitaire: number;
}

export interface LigneCout {
  readonly rang: number;
  readonly denreeId: string;
  /** `null` : le catalogue ne connaît plus la denrée. */
  readonly denree: string | null;
  /** Quantité en unité principale ; `null` si l'unité de la recette ne s'y convertit pas. */
  readonly quantite: number | null;
  readonly uniteId: string | null;
  readonly cout: number | null;
  readonly cause: CauseSansCout | null;
  readonly offre: OffreRetenue | null;
}

/** Coût d'une recette au site et à la date ; partiel, `cout` est un minimum et l'intervalle est `null`. */
export interface CoutRecette {
  readonly recetteId: string;
  readonly nom: string;
  readonly typePlatId: string;
  readonly version: number;
  readonly portions: number;
  readonly cout: number;
  readonly coutParPortion: number;
  readonly estPartiel: boolean;
  /** Devise de tenue du tenant (code ISO 4217, VF-44) dans laquelle s'écrivent les montants. */
  readonly devise: string;
  /** `null` : coût partiel, ou type de plat sans bornes. */
  readonly intervalle: IntervalleCout | null;
  readonly lignes: readonly LigneCout[];
}

/** Bornes du coût par portion d'un type de plat, dans la devise de tenue (VF-88), et leur version (verrou optimiste, ADR 0040). */
export interface Bornes {
  readonly typePlatId: string;
  readonly borneBasse: number;
  readonly borneHaute: number;
  /** Devise de tenue du tenant (code ISO 4217). */
  readonly devise: string;
  readonly version: number;
}

/** Bornes saisies, telles que tapées (« 0,70 » ou « 0.70 ») ; le serveur les valide au cent. */
export interface SaisieBornes {
  readonly borneBasse: string;
  readonly borneHaute: string;
}

/** Filtres de l'écran ; `date` vide : le jour du serveur ; `typePlatId` vide : tous les types. */
export interface FiltresCout {
  readonly siteId: string;
  readonly date: string;
  readonly typePlatId: string;
}

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}
