import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { PortabiliteGateway } from "../../application/port/PortabiliteGateway";
import type { PageExports } from "../../domaine/modele/Export";

const EXPORTS = "/api/v1/portabilite/exports";
const TAILLE = 20;

export class PortabiliteGatewayHttp implements PortabiliteGateway {
  constructor(private readonly http: ClientHttp) {}

  exporter(motif: string): Promise<FichierTelecharge> {
    return this.http.telecharger(EXPORTS, { motif });
  }

  listerExports(page: number): Promise<PageExports> {
    return this.http.lire<PageExports>(`${EXPORTS}?page=${String(page)}&taille=${String(TAILLE)}`);
  }
}
