/** Modes de connexion par mot de passe que l'organisation propose (VM-06, CA-1) ; une organisation inconnue n'a que la locale. */
export interface ModesConnexion {
  readonly locale: boolean;
  readonly annuaire: boolean;
}

/** Mode retenu pour le formulaire organisation, identifiant et mot de passe. */
export type ModeConnexion = "locale" | "annuaire";

/**
 * Défi émis quand le second facteur est exigé (origine hors des plages internes, CA-7) : il n'ouvre aucune route protégée et ne vit
 * que dans l'état de l'écran, jamais dans le cache, l'URL ou le stockage (ASVS V3.2).
 */
export interface DefiSecondFacteur {
  readonly defi: string;
  readonly expireLe: string;
}

/** Issue d'une authentification par mot de passe : session ouverte (jeton), ou second facteur à présenter. */
export type IssueAuthentification =
  | { readonly nature: "session"; readonly jeton: string }
  | { readonly nature: "defi"; readonly defi: DefiSecondFacteur };

/** Issue vue par l'écran : la session est déjà ouverte, ou le défi attend son code. */
export type IssueConnexion = { readonly nature: "ouverte" } | { readonly nature: "defi"; readonly defi: DefiSecondFacteur };

/** Code de vérification présenté avec le défi : TOTP à 6 chiffres ou code de secours. */
export interface VerificationSecondFacteur {
  readonly organisation: string;
  readonly defi: string;
  readonly code: string;
}

/**
 * Confirmation de l'enrôlement : premier code de l'application et mot de passe ressaisi au démarrage (ASVS V3.7.1, ADR 0045). Le mot
 * de passe ne vit que dans l'état de la mutation, jamais dans le cache, l'URL ou le stockage.
 */
export interface ConfirmationEnrolement {
  readonly code: string;
  readonly motDePasse: string;
}

/** État du second facteur du compte de la session ouverte. */
export interface EtatSecondFacteur {
  readonly estActif: boolean;
  readonly codesSecoursRestants: number;
}

/**
 * Enrôlement démarré (CA-10) : clé lisible (Base32 groupée par 4), URL `otpauth` et matrice du code QR (une chaîne de « 0 » et « 1 »
 * par rangée, sans zone de silence). Le secret n'est montré qu'ici, une fois.
 */
export interface EnrolementSecondFacteur {
  readonly cle: string;
  readonly uri: string;
  readonly qr: readonly string[];
}
