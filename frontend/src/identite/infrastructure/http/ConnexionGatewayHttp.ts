import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { ConnexionGateway } from "../../application/port/ConnexionGateway";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { OrganisationConnexion, OrganisationListee, ProfilConnexion } from "../../domaine/modele/Connexion";

const RACINE = "/api/v1/developpement";
const CONNEXION = "/api/v1/connexion";

interface OrganisationDto {
  readonly code: string;
  readonly nom: string;
  readonly emetteur: string;
  readonly clientId: string;
  readonly etendue: string;
}

export class ConnexionGatewayHttp implements ConnexionGateway {
  constructor(private readonly http: ClientHttp) {}

  profils(): Promise<readonly ProfilConnexion[]> {
    return this.http.lire<readonly ProfilConnexion[]>(`${RACINE}/profils`);
  }

  async ouvrir(profil: string): Promise<string> {
    return (await this.http.envoyer<{ readonly jeton: string }>(`${RACINE}/sessions`, { profil })).jeton;
  }

  organisations(): Promise<readonly OrganisationListee[]> {
    return this.http.lire<readonly OrganisationListee[]>(`${CONNEXION}/organisations`);
  }

  /** Code inconnu, organisation suspendue ou sans fournisseur : 404, une seule réponse. */
  async organisation(code: string): Promise<OrganisationConnexion | null> {
    try {
      const dto = await this.http.lire<OrganisationDto>(`${CONNEXION}/organisations/${encodeURIComponent(code)}`);
      return { code: dto.code, nom: dto.nom, cible: { emetteur: dto.emetteur, client: dto.clientId, etendue: dto.etendue } };
    } catch (erreur) {
      if (erreur instanceof ErreurApi && erreur.statut === 404) return null;
      throw erreur;
    }
  }

  async estRattachee(): Promise<boolean> {
    return (await this.http.lire<{ readonly estRattache: boolean }>(`${CONNEXION}/compte`)).estRattache;
  }

  async delaiInactivite(): Promise<number> {
    return (await this.http.lire<{ readonly inactiviteMinutes: number }>(`${CONNEXION}/session`)).inactiviteMinutes;
  }

  async accepterInvitation(code: string): Promise<void> {
    await this.http.envoyer<unknown>(`${CONNEXION}/invitation`, { code });
  }
}
