import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { ConnexionAnnuaireGateway } from "../../application/port/ConnexionAnnuaireGateway";
import type { IdentifiantsLocaux } from "../../domaine/modele/ConnexionLocale";
import type { IssueAuthentification, ModesConnexion } from "../../domaine/modele/SecondFacteur";
import type { IssueAuthentificationDto, ModesConnexionDto } from "../dto/SecondFacteurDto";
import { versIssueAuthentification } from "../mappeur/mappeurSecondFacteur";

const CONNEXION = "/api/v1/connexion";

/** Routes publiques de la connexion par l'annuaire (VM-06 §4) : le mot de passe ne passe que dans le corps, jamais dans l'URL. */
export class ConnexionAnnuaireGatewayHttp implements ConnexionAnnuaireGateway {
  constructor(private readonly http: ClientHttp) {}

  async modes(organisation: string): Promise<ModesConnexion> {
    const lus = await this.http.lire<ModesConnexionDto>(`${CONNEXION}/modes?${new URLSearchParams({ organisation }).toString()}`);
    return { locale: lus.locale, annuaire: lus.annuaire };
  }

  async ouvrirSession(identifiants: IdentifiantsLocaux): Promise<IssueAuthentification> {
    return versIssueAuthentification(await this.http.envoyer<IssueAuthentificationDto>(`${CONNEXION}/annuaire/sessions`, identifiants));
  }
}
