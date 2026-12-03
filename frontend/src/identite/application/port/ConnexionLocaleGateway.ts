import type { DefinitionMotDePasse, DemandeReinitialisation, IdentifiantsLocaux, PolitiqueMotDePasse } from "../../domaine/modele/ConnexionLocale";
import type { IssueAuthentification } from "../../domaine/modele/SecondFacteur";

/**
 * Connexion par compte local (VM-02, ADR 0039) : ouverture et réinitialisation par des routes publiques, appelées sans session ;
 * déconnexion et renouvellement par la session locale ouverte. Un refus de connexion ne dit jamais si l'organisation, le compte ou le
 * mot de passe est en cause.
 */
export interface ConnexionLocaleGateway {
  /**
   * Ouvre une session locale : rend le jeton signé par la plateforme, manipulé comme celui de la démonstration, ou le défi du second
   * facteur exigé hors des plages internes de l'organisme (VM-06, CA-7).
   */
  ouvrirSession(identifiants: IdentifiantsLocaux): Promise<IssueAuthentification>;
  /** Demande un lien de réinitialisation ; toujours accepté, que le compte existe ou non. */
  demanderReinitialisation(demande: DemandeReinitialisation): Promise<void>;
  /** Définit le mot de passe par le jeton du lien ; chaque règle non respectée est nommée dans l'erreur. */
  definirMotDePasse(definition: DefinitionMotDePasse): Promise<void>;
  /** Politique annoncée avant la saisie ; une organisation inconnue reçoit la politique par défaut. */
  politique(organisation: string): Promise<PolitiqueMotDePasse>;
  /** Ferme côté serveur toutes les sessions locales du compte de la session ouverte : son jeton ne vaut plus rien, même copié. */
  fermerSessions(): Promise<void>;
  /** Nouveau jeton de la session locale ouverte, dont l'échéance est le délai d'inactivité du tenant. */
  renouvelerSession(): Promise<string>;
}
