import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { ParametresSynchronisationGateway } from "../../application/port/ParametresSynchronisationGateway";
import type { ParametresSynchronisation } from "../../domaine/modele/ParametresSynchronisation";

const PARAMETRES = "/api/v1/synchronisation/parametres";

/** Saisie en nombre ; vide, elle part absente pour que le serveur la refuse sur son champ, jamais remplacée par une valeur. */
function dureeSaisie(saisie: string): number | null {
  const texte = saisie.trim().replace(",", ".");
  return texte === "" ? null : Number(texte);
}

export class ParametresSynchronisationGatewayHttp implements ParametresSynchronisationGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireParametres(): Promise<ParametresSynchronisation> {
    const { dureeHorsLigneHeures, dureeMinimumHeures, dureeMaximumHeures, version } =
      await this.http.lire<ParametresSynchronisation>(PARAMETRES);
    return { dureeHorsLigneHeures, dureeMinimumHeures, dureeMaximumHeures, version };
  }

  async remplacerParametres(duree: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(PARAMETRES, { dureeHorsLigneHeures: dureeSaisie(duree) }, version);
  }
}
