import type { SessionLocaleDto } from "./ConnexionLocaleDto";

/** Second facteur exigé (202) : défi à présenter avec le code, valable quelques minutes. */
export interface DefiSecondFacteurDto {
  readonly defi: string;
  readonly expireLe: string;
}

/** Réponse d'une authentification par mot de passe : 201 (session) ou 202 (défi). */
export type IssueAuthentificationDto = SessionLocaleDto | DefiSecondFacteurDto;

/** `GET /api/v1/connexion/modes`. */
export interface ModesConnexionDto {
  readonly locale: boolean;
  readonly annuaire: boolean;
}

/** `GET /api/v1/connexion/second-facteur`. */
export interface EtatSecondFacteurDto {
  readonly estActif: boolean;
  readonly codesSecoursRestants: number;
}

/** `POST /api/v1/connexion/second-facteur/enrolement` (201). */
export interface EnrolementSecondFacteurDto {
  readonly cle: string;
  readonly uri: string;
  readonly qr: readonly string[];
}

/** `POST /api/v1/connexion/second-facteur/enrolement/confirmation` (200). */
export interface CodesSecoursDto {
  readonly codesSecours: readonly string[];
}
