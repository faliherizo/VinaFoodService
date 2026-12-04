/** Jeton SCIM du tenant (VF-26, ADR 0111) : son état seulement ; le jeton lui-même n'est jamais relu. */
export interface EtatJetonScim {
  readonly actif: boolean;
  /** Instant ISO de l'émission, absent sans jeton. */
  readonly emisLe: string | null;
}

/** Jeton tout juste émis : montré une seule fois, à copier dans l'application d'entreprise du client. */
export interface JetonScimEmis {
  readonly jeton: string;
  readonly emisLe: string;
}

/** Groupe du répertoire du client poussé par SCIM, et les rôles du tenant que l'administration lui lie. */
export interface GroupeProvisionne {
  readonly id: string;
  readonly nom: string;
  readonly nombreMembres: number;
  readonly roleIds: readonly string[];
}

/** Second facteur exigé pour les fonctions administratives (ENF-10) et preuve attendue du fournisseur fédéré (`mfa`, `c1`…). */
export interface ProtectionAdministration {
  readonly secondFacteurExige: boolean;
  readonly preuve: string;
}
