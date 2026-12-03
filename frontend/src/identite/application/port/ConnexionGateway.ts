import type { OrganisationConnexion, OrganisationListee, ProfilConnexion } from "../../domaine/modele/Connexion";

/**
 * Connexion (MT-02 ter) : profils proposés et ouverture d'une session pour l'un d'eux, rendue sous forme de jeton. Servie par
 * l'émetteur de démonstration en profil local (ADR 0018) ; ailleurs, les profils sont refusés et la connexion passe par le
 * fournisseur d'identité de l'organisation (MT-02).
 */
export interface ConnexionGateway {
  profils(): Promise<readonly ProfilConnexion[]>;
  ouvrir(profil: string): Promise<string>;
  /** Organisations que l'éditeur a rendues visibles (MT-12 b) ; les autres ne se joignent que par leur lien direct. */
  organisations(): Promise<readonly OrganisationListee[]>;
  /** Organisation par son code (lien direct) ; inconnue, suspendue ou sans fournisseur : `null`, sans distinction. */
  organisation(code: string): Promise<OrganisationConnexion | null>;
  /** La personne connectée a-t-elle un compte dans l'application (MT-12 a, CA-4) ? */
  estRattachee(): Promise<boolean>;
  /** Rattache l'identité connectée au compte désigné par ce code d'invitation (CA-8). */
  accepterInvitation(code: string): Promise<void>;
  /** Délai d'inactivité du tenant de la session, en minutes (B.8.3, ST-25). */
  delaiInactivite(): Promise<number>;
}
