/** Session de l'utilisateur (MT-06 a) : sujet, permissions effectives, indicateurs visibles du tableau de bord dans l'ordre. */
export interface Session {
  readonly sujet: string;
  readonly permissions: readonly string[];
  readonly indicateurs: readonly string[];
}

/** Composition du tableau de bord du tenant : retenus dans l'ordre, disponibles (code), provenance. */
export interface TableauDeBord {
  readonly indicateurs: readonly string[];
  readonly disponibles: readonly string[];
  readonly estParDefaut: boolean;
}
