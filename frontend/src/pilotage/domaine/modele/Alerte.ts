import type { SitePilotage } from "./Rapport";

/** Types d'alerte du catalogue (EF-47, ADR 0149) : chacun a ses sources, son seuil et son activation, données du tenant. */
export type TypeAlerte = "UTILISER_EN_PRIORITE" | "DATE_LIMITE" | "SURPLUS" | "INVENTAIRE_CRITIQUE" | "ECART" | "ANOMALIE" | "BUDGET";

/** Gravité d'une alerte, de la plus grave à la moins grave. */
export type GraviteAlerte = "CRITIQUE" | "AVERTISSEMENT" | "INFORMATION";

/** État d'une alerte pour le tenant : nouvelle tant que personne ne l'a accusée. */
export type EtatAlerte = "NOUVELLE" | "VUE" | "TRAITEE";

/** Écran où l'on agit sur l'objet d'une alerte. */
export type EcranAlerte = "LOTS" | "REGISTRE_CONGELATION" | "REGISTRE_SURPLUS" | "INVENTAIRE" | "RAPPORTS_PERTES" | "ANOMALIES" | "BUDGETS";

/** Facteur publié qui explique une alerte (ADR 0104) : date, quantité, seuil appliqué… */
export interface FacteurAlerte {
  readonly code: string;
  readonly valeur: string;
}

/** Alerte calculée à la lecture : son objet, son site, sa gravité, ses facteurs et l'écran où agir. */
export interface Alerte {
  readonly cle: string;
  readonly type: TypeAlerte;
  readonly gravite: GraviteAlerte;
  readonly etat: EtatAlerte;
  readonly siteId: string;
  readonly nomSite: string;
  readonly objetId: string;
  readonly nomObjet: string;
  readonly echeance: string | null;
  readonly facteurs: readonly FacteurAlerte[];
  readonly ecran: EcranAlerte;
}

/** Page d'alertes, sites où des alertes sont lisibles, et sources indisponibles (annoncées, jamais tues). */
export interface PageAlertes {
  readonly alertes: readonly Alerte[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
  readonly sites: readonly SitePilotage[];
  readonly indisponibles: readonly string[];
}

/** Filtres de la liste ; chaîne vide : tous (l'état vide ne montre que les alertes actives). */
export interface FiltresAlertes {
  readonly siteId: string;
  readonly type: string;
  readonly gravite: string;
  readonly etat: string;
}

/** Accusé d'une alerte : vue, ou traitée avec un motif. */
export interface AccuseAlerte {
  readonly cle: string;
  readonly siteId: string;
  readonly etat: "VUE" | "TRAITEE";
  readonly motif: string;
}

/** Unité du seuil d'un type. */
export type UniteSeuil = "JOURS" | "PORTIONS" | "POURCENTAGE";

/** Réglage d'un type : activation, seuil et ses bornes. */
export interface ReglageAlerte {
  readonly type: TypeAlerte;
  readonly actif: boolean;
  readonly seuil: number;
  readonly unite: UniteSeuil;
  readonly minimum: number;
  readonly maximum: number;
  readonly parDefaut: number;
}

/** Niveau critique d'une denrée, pour un site ou pour tous (`siteId` nul) ; nom et unité nuls si la denrée a disparu. */
export interface NiveauCritique {
  readonly denreeId: string;
  readonly nomDenree: string | null;
  readonly uniteId: string | null;
  readonly siteId: string | null;
  readonly quantite: number;
}

/** Paramètres des alertes du tenant, à leur version (ETag). */
export interface ParametresAlertes {
  readonly reglages: readonly ReglageAlerte[];
  readonly niveaux: readonly NiveauCritique[];
  readonly version: number;
}

/** Saisie des paramètres : les nombres tels que tapés, contrôlés par le serveur. */
export interface SaisieParametresAlertes {
  readonly reglages: readonly { readonly type: TypeAlerte; readonly actif: boolean; readonly seuil: string }[];
  readonly niveaux: readonly { readonly denreeId: string; readonly siteId: string | null; readonly quantite: string }[];
}

/** Denrée proposée pour un niveau critique. */
export interface DenreeAlerte {
  readonly id: string;
  readonly nom: string;
  readonly uniteId: string | null;
}

/** Cible d'un abonnement aux alertes (VF-50) : un type, à un site ou à tous les sites lisibles (`siteId` nul). */
export interface CibleAbonnement {
  readonly siteId: string | null;
  readonly type: TypeAlerte;
}

/** Site lisible et types dont la source y est lisible, donc qu'on peut y suivre. */
export interface SiteAbonnable {
  readonly id: string;
  readonly nom: string;
  readonly types: readonly TypeAlerte[];
}

/** Mon abonnement et ce que je peux suivre. */
export interface MesAbonnements {
  readonly cibles: readonly CibleAbonnement[];
  readonly sites: readonly SiteAbonnable[];
}

/** Rôle du tenant et ses cibles d'abonnement. */
export interface RoleAbonne {
  readonly id: string;
  readonly nom: string;
  readonly cibles: readonly CibleAbonnement[];
}

/** Abonnements des rôles et sites du tenant. */
export interface AbonnementsRoles {
  readonly roles: readonly RoleAbonne[];
  readonly sites: readonly SitePilotage[];
}

/** Avis d'une alerte nouvelle : type, site, lien vers la liste filtrée, émission et lecture ; rien d'autre de l'alerte. */
export interface AvisAlerte {
  readonly id: string;
  readonly type: TypeAlerte;
  readonly siteId: string;
  readonly nomSite: string | null;
  readonly lien: string;
  readonly emisLe: string;
  readonly lu: boolean;
}

/** Page de mes avis et nombre de non lus. */
export interface PageAvis {
  readonly avis: readonly AvisAlerte[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
  readonly nonLus: number;
}

/** Langue du résumé par courriel des avis (VF-59). */
export type LangueAvis = "fr-CA" | "en-CA";

/**
 * Canal de mes avis (VF-59) : les avis restent dans l'application ; résumé par courriel consenti ou non, à l'adresse nominative de
 * mon compte (nulle s'il n'en a pas), dans ma langue, au plus le plafond quotidien du tenant.
 */
export interface CanalAvis {
  readonly adresse: string | null;
  readonly courriel: boolean;
  readonly consentiLe: string | null;
  readonly retireLe: string | null;
  readonly langue: LangueAvis;
  readonly plafondQuotidien: number;
}

/** Choix transmis : le courriel exige le consentement explicite coché. */
export interface ChoixCanalAvis {
  readonly courriel: boolean;
  readonly consentement: boolean;
  readonly langue: LangueAvis;
}

/** Plafond quotidien des courriels d'avis par personne, et ses bornes (VF-59). */
export interface PlafondCourriels {
  readonly plafondQuotidien: number;
  readonly minimum: number;
  readonly maximum: number;
}
