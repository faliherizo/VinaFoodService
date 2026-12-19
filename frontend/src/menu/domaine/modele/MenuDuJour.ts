import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Présence d'un allergène dans un mets : ingrédient qui le contient ou traces possibles. */
export type PresenceAllergene = "CONTIENT" | "TRACES";

/** Site dont le résident peut lire le menu du jour (portée `menu.consulter-jour`). */
export interface SiteMenuDuJour {
  readonly id: string;
  readonly nom: string;
}

/** Allergène calculé d'un mets, valeur du catalogue du tenant. */
export interface AllergeneMets {
  readonly id: string;
  readonly libelles: Libelles;
  readonly presence: PresenceAllergene;
}

/** Mets servi au repas : nom, type de plat (nul s'il n'est pas classé) et allergènes. */
export interface MetsDuJour {
  readonly recetteId: string;
  readonly nom: string;
  readonly typePlat: { readonly id: string; readonly libelles: Libelles } | null;
  readonly allergenes: readonly AllergeneMets[];
}

/** Repas du jour, dans l'ordre des types de repas du tenant. */
export interface RepasDuJour {
  readonly typeRepasId: string;
  readonly libelles: Libelles;
  readonly mets: readonly MetsDuJour[];
}

/**
 * Menu du jour d'un site (VF-42, ADR 0170) : sites consultables, site et jour lus (nuls sans site consultable), jour courant au
 * fuseau du site, veille et lendemain dans la fenêtre (nuls au-delà). Ni coût, ni cycle, ni personne.
 */
export interface MenuDuJour {
  readonly site: SiteMenuDuJour | null;
  readonly sites: readonly SiteMenuDuJour[];
  readonly jour: string | null;
  readonly aujourdhui: string | null;
  readonly precedent: string | null;
  readonly suivant: string | null;
  readonly publie: boolean;
  readonly repas: readonly RepasDuJour[];
}
