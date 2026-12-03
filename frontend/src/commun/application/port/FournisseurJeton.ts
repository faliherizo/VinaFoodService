/** Portée du jeton : un tenant, ou la console de la plateforme (ADR 0011). */
export type PorteeSession = "locataire" | "plateforme";

/** Session de l'utilisateur : jeton d'accès et tenant qu'il désigne (le serveur reste seul juge du tenant). */
export interface FournisseurJeton {
  jeton(): string;
  locataire(): string;
  portee(): PorteeSession;
  /** Permissions portées par un jeton de plateforme (le serveur ignore celles d'un jeton de tenant, résolues par ses rôles). */
  permissionsPlateforme(): readonly string[];
  /** Vrai si un jeton est présent et non expiré : sinon, aucune page de l'application n'est accessible (MT-02 ter). */
  estOuverte(): boolean;
}
