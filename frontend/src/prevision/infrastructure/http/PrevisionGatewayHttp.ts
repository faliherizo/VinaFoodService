import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { PrevisionGateway } from "../../application/port/PrevisionGateway";
import type { Contingent, NouveauContingent, NouvelleCedule, Site } from "../../domaine/modele/Contingent";
import type { ContingentDto } from "../dto/ContingentDto";
import type { IdentifiantCreeDto } from "../dto/IdentifiantCreeDto";
import type { SiteDto } from "../dto/SiteDto";
import { versContingent, versDemandeCedule, versDemandeContingent, versSite } from "../mappeur/mappeurPrevision";

const CONTINGENTS = "/api/v1/prevision/contingents";
const SITES = "/api/v1/installations";

export class PrevisionGatewayHttp implements PrevisionGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerContingents(): Promise<readonly Contingent[]> {
    return (await this.http.lire<readonly ContingentDto[]>(CONTINGENTS)).map(versContingent);
  }

  async creerContingent(nouveau: NouveauContingent): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(CONTINGENTS, versDemandeContingent(nouveau))).id;
  }

  async ajouterCedule(contingent: string, nouvelle: NouvelleCedule): Promise<string> {
    const chemin = `${CONTINGENTS}/${encodeURIComponent(contingent)}/cedules`;
    return (await this.http.envoyer<IdentifiantCreeDto>(chemin, versDemandeCedule(nouvelle))).id;
  }

  async listerSites(): Promise<readonly Site[]> {
    return (await this.http.lire<readonly SiteDto[]>(SITES)).map(versSite);
  }
}
