import type { CibleConnexion } from "../../domaine/modele/Connexion";

/**
 * Fournisseur d'identité de l'organisation (ST-14, ADR 0026 : Keycloak fédéré à l'AD) : connexion par le flux « authorization
 * code » avec PKCE, puis renouvellement du jeton d'accès. Aucun jeton dans une URL.
 */
export interface FournisseurIdentite {
  /** Vrai si le fournisseur répond (sa configuration publique est lisible). */
  estDisponible(): Promise<boolean>;
  /**
   * Adresse de la page de connexion du fournisseur de l'organisation (par défaut, celui de démonstration) ; mémorise le vérificateur
   * PKCE, l'état, le nonce, la page de retour et le fournisseur.
   */
  adresseConnexion(retour: string, organisation?: CibleConnexion): Promise<string>;
  /** Échange le code reçu (état vérifié) contre un jeton d'accès ; rend aussi la page de retour mémorisée. */
  echanger(code: string, etat: string): Promise<{ readonly jeton: string; readonly retour: string }>;
  /** Nouveau jeton d'accès par le jeton de renouvellement mémorisé ; `null` s'il n'y en a pas ou si le fournisseur le refuse. */
  renouveler(): Promise<string | null>;
  /** Délai d'inactivité du royaume (ms), connu après une connexion par le fournisseur ; `null` pour une autre session. */
  inactivite(): number | null;
  /** Oublie le jeton de renouvellement et le délai (déconnexion de l'onglet). */
  oublier(): void;
}
