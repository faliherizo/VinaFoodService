/** Session de l'utilisateur (MT-06 a) : sujet, permissions effectives, indicateurs visibles du tableau de bord dans l'ordre. */
export interface Session {
  readonly sujet: string;
  readonly permissions: readonly string[];
  readonly indicateurs: readonly string[];
}

/** Rôle du tenant auquel un profil de composition se rattache (VF-52). */
export interface RoleTableau {
  readonly id: string;
  readonly nom: string;
}

/**
 * Profil de composition du tableau de bord (VF-52, ADR 0180) : donnée du tenant rattachée à ses rôles. Une personne voit la
 * composition du profil de ses rôles de plus forte priorité (1 la plus forte), sinon celle du tenant.
 */
export interface ProfilComposition {
  readonly id: string;
  readonly nom: string;
  readonly priorite: number;
  readonly roles: readonly string[];
  readonly indicateurs: readonly string[];
  readonly version: number;
}

/** Contenu saisi d'un profil ; une priorité vide est nulle, et refusée par le serveur. */
export interface ContenuProfil {
  readonly nom: string;
  readonly priorite: number | null;
  readonly roles: readonly string[];
  readonly indicateurs: readonly string[];
}

/** Composition du tableau de bord du tenant : retenus dans l'ordre, disponibles (code), provenance ; ses profils et ses rôles. */
export interface TableauDeBord {
  readonly indicateurs: readonly string[];
  readonly disponibles: readonly string[];
  readonly estParDefaut: boolean;
  readonly profils: readonly ProfilComposition[];
  readonly roles: readonly RoleTableau[];
}
