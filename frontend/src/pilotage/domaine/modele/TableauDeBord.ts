import type { Periode, SitePilotage } from "./Rapport";

/** Profils des tableaux de bord (EF-60, ADR 0141) : des horizons, pas des rôles ; le serveur n'offre que ceux que la portée permet. */
export type ProfilTableau = "TERRAIN" | "GESTIONNAIRE" | "DIRECTION" | "ORGANISATION";

/** Unité de la valeur d'un indicateur. */
/** Unité de la valeur d'un indicateur ; le budget consommé est un pourcentage du budget au jour (VF-52). */
export type UniteIndicateur = "MONTANT" | "NOMBRE" | "PERSONNES" | "POURCENTAGE";

/** Horizon d'un indicateur : la période du profil, le jour même ou l'état à l'instant de la lecture. */
export type HorizonIndicateur = "PERIODE" | "JOUR" | "INSTANT";

/** Facteur publié qui explique une valeur (ADR 0104). */
export interface FacteurIndicateur {
  readonly code: string;
  readonly valeur: number;
}

/** Valeur d'un indicateur à un site compté. */
export interface ValeurSiteIndicateur {
  readonly siteId: string;
  readonly nom: string;
  readonly valeur: number;
}

/**
 * Indicateur d'un tableau de bord : disponible avec sa valeur (nulle si rien n'est mesurable), ou indisponible avec le motif de
 * son échec — jamais un zéro inventé.
 */
export interface IndicateurTableau {
  readonly code: string;
  readonly unite: UniteIndicateur;
  readonly horizon: HorizonIndicateur;
  readonly disponible: boolean;
  readonly motif: string | null;
  readonly periode: Periode;
  readonly periodeComparee: Periode | null;
  readonly nombreSites: number;
  readonly valeur: number | null;
  readonly valeurComparee: number | null;
  readonly partiel: boolean;
  readonly facteurs: readonly FacteurIndicateur[];
  readonly parSite: readonly ValeurSiteIndicateur[];
  /** Devise de tenue des montants de ses facteurs (ISO 4217) ; nulle si l'indicateur n'en publie pas (VF-52). */
  readonly devise: string | null;
}

/** Tableau de bord d'un profil ; sans profil offert, `profil` est nul et la liste des indicateurs vide. */
export interface TableauDeBordPilotage {
  readonly profil: ProfilTableau | null;
  readonly profils: readonly ProfilTableau[];
  readonly periode: Periode;
  readonly periodeComparee: Periode | null;
  readonly siteId: string | null;
  readonly sites: readonly SitePilotage[];
  readonly indicateurs: readonly IndicateurTableau[];
  /** Nom du profil de composition du tenant retenu pour l'utilisateur ; nul : la composition du tenant (VF-52, ADR 0180). */
  readonly composition: string | null;
}

/** Profil et site demandés ; nuls : le premier profil offert, le premier site lisible pour le terrain. */
export interface ChoixTableau {
  readonly profil: ProfilTableau | null;
  readonly siteId: string | null;
}
