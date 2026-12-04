/** `GET /api/v1/acces/scim` : état du jeton SCIM du tenant. */
export interface EtatJetonScimDto {
  readonly actif: boolean;
  readonly emisLe?: string | null;
}

/** `POST /api/v1/acces/scim/jeton` (201, `Cache-Control: no-store`). */
export interface JetonScimEmisDto {
  readonly jeton: string;
  readonly emisLe: string;
}

/** Élément de `GET /api/v1/acces/groupes-provisionnes`. */
export interface GroupeProvisionneDto {
  readonly id: string;
  readonly nom: string;
  readonly nombreMembres: number;
  readonly roleIds: readonly string[];
}

/** `GET` et `PUT /api/v1/acces/protection-administration`. */
export interface ProtectionAdministrationDto {
  readonly secondFacteurExige: boolean;
  readonly preuve: string;
}
