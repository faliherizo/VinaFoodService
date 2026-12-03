import type {
  ConfirmationEnrolement, EnrolementSecondFacteur, EtatSecondFacteur, VerificationSecondFacteur,
} from "../../domaine/modele/SecondFacteur";

/**
 * Second facteur TOTP (VM-06, CA-7 à CA-12) : la vérification du défi est publique (aucune session n'est encore ouverte) ; l'état et
 * l'enrôlement exigent une session ouverte de la plateforme, jamais le seul mot de passe.
 */
export interface SecondFacteurGateway {
  /** Présente le code avec le défi ; rend le jeton de la session ouverte. */
  verifier(verification: VerificationSecondFacteur): Promise<string>;
  etat(): Promise<EtatSecondFacteur>;
  /**
   * Nouveau secret en attente de confirmation, depuis le réseau de l'établissement et sur le mot de passe ressaisi (403 sinon) ;
   * remplace une attente antérieure, refusé (409) si le second facteur est actif.
   */
  demarrerEnrolement(motDePasse: string): Promise<EnrolementSecondFacteur>;
  /** Confirme par un premier code, avec le mot de passe ressaisi ; rend les codes de secours, montrés une seule fois. */
  confirmerEnrolement(confirmation: ConfirmationEnrolement): Promise<readonly string[]>;
}
