import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { PageExports } from "../../domaine/modele/Export";

/** Export complet du tenant et registre des exports (MT-09 a). */
export interface PortabiliteGateway {
  exporter(motif: string): Promise<FichierTelecharge>;
  listerExports(page: number): Promise<PageExports>;
}
