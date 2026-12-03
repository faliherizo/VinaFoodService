import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { ConnexionLocaleGateway } from "../../application/port/ConnexionLocaleGateway";
import type { DefinitionMotDePasse, DemandeReinitialisation, IdentifiantsLocaux, PolitiqueMotDePasse } from "../../domaine/modele/ConnexionLocale";
import type { IssueAuthentification } from "../../domaine/modele/SecondFacteur";
import type { ReglesMotDePasseDto, SessionLocaleDto } from "../dto/ConnexionLocaleDto";
import type { IssueAuthentificationDto } from "../dto/SecondFacteurDto";
import { versPolitiqueMotDePasse } from "../mappeur/mappeurConnexionLocale";
import { versIssueAuthentification } from "../mappeur/mappeurSecondFacteur";

const RACINE = "/api/v1/connexion/locale";

/**
 * Routes de la connexion locale (VM-02 §4) : publiques, sauf la déconnexion et le renouvellement, qui portent le jeton de la session
 * ouverte ; les secrets ne passent que dans le corps, jamais dans l'URL.
 */
export class ConnexionLocaleGatewayHttp implements ConnexionLocaleGateway {
  constructor(private readonly http: ClientHttp) {}

  async ouvrirSession(identifiants: IdentifiantsLocaux): Promise<IssueAuthentification> {
    return versIssueAuthentification(await this.http.envoyer<IssueAuthentificationDto>(`${RACINE}/sessions`, identifiants));
  }

  async demanderReinitialisation(demande: DemandeReinitialisation): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/reinitialisations`, demande);
  }

  async definirMotDePasse(definition: DefinitionMotDePasse): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/mot-de-passe`, definition);
  }

  async politique(organisation: string): Promise<PolitiqueMotDePasse> {
    return versPolitiqueMotDePasse(await this.http.lire<ReglesMotDePasseDto>(
      `${RACINE}/politique?${new URLSearchParams({ organisation }).toString()}`));
  }

  async fermerSessions(): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/deconnexion`, {});
  }

  async renouvelerSession(): Promise<string> {
    return (await this.http.envoyer<SessionLocaleDto>(`${RACINE}/renouvellement`, {})).jeton;
  }
}
