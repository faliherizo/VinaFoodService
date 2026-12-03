import type { IdentifiantsLocaux } from "../../domaine/modele/ConnexionLocale";
import type { IssueAuthentification, ModesConnexion } from "../../domaine/modele/SecondFacteur";

/**
 * Connexion par l'annuaire LDAPS de l'organisme (VM-06, ADR 0045) : routes publiques, appelées sans session. Mêmes refus que la
 * connexion locale (401 unique, débit, capacité) ; un annuaire injoignable vaut 503 `identite.annuaire.indisponible`.
 */
export interface ConnexionAnnuaireGateway {
  /** Modes proposés par l'organisation ; un code inconnu reçoit la locale seule, comme un organisme sans annuaire. */
  modes(organisation: string): Promise<ModesConnexion>;
  /** Liaison LDAPS avec les identifiants de la personne : session ouverte, ou second facteur exigé hors réseau. */
  ouvrirSession(identifiants: IdentifiantsLocaux): Promise<IssueAuthentification>;
}
