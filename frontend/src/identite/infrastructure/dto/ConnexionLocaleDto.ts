/** Session ouverte par compte local (`POST /api/v1/connexion/locale/sessions`, 201). */
export interface SessionLocaleDto {
  readonly jeton: string;
  readonly expireLe: string;
}

/** Règles du mot de passe de l'organisation (`GET /api/v1/connexion/locale/politique`). */
export interface ReglesMotDePasseDto {
  readonly longueurMinimale: number;
}
