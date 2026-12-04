import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { LicencesGateway } from "../../application/port/LicencesGateway";
import type { CriteresReleves, PageReleves } from "../../domaine/modele/Licences";

const TAILLE = 20;

/** Paramètres de requête de l'historique des licences : bornes vides omises, page et taille fixées. */
export function parametresReleves(criteres: CriteresReleves, page: number): string {
  const parametres = new URLSearchParams();
  if (criteres.du !== "") parametres.set("du", criteres.du);
  if (criteres.au !== "") parametres.set("au", criteres.au);
  parametres.set("page", String(page));
  parametres.set("taille", String(TAILLE));
  return parametres.toString();
}

export class LicencesGatewayHttp implements LicencesGateway {
  constructor(private readonly http: ClientHttp) {}

  releves(criteres: CriteresReleves, page: number): Promise<PageReleves> {
    return this.http.lire<PageReleves>(`/api/v1/licences/releves?${parametresReleves(criteres, page)}`);
  }
}
