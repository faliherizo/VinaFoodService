import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { PilotageGateway } from "../../application/port/PilotageGateway";
import type { EvolutionCouts, FormatExport, ParametresRapport, RapportCouts, ReferencesPilotage } from "../../domaine/modele/Rapport";
import type { ChoixTableau, TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";
import { versRecherche } from "../../domaine/regle/rapports";
import type { EvolutionCoutsDto, RapportCoutsDto, ReferencesPilotageDto, TableauDeBordPilotageDto } from "../dto/PilotageDto";
import { versEvolution, versRapport, versReferences } from "../mappeur/mappeurPilotage";
import { versTableauDeBord } from "../mappeur/mappeurTableauDeBord";

const PILOTAGE = "/api/v1/pilotage";
const RAPPORT = `${PILOTAGE}/rapports/couts`;
/** Lignes par page : celles que le graphique de comparaison montre sans défilement. */
const TAILLE = "20";

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(parametres).toString();
}

export class PilotageGatewayHttp implements PilotageGateway {
  constructor(private readonly http: ClientHttp) {}

  async references(): Promise<ReferencesPilotage> {
    return versReferences(await this.http.lire<ReferencesPilotageDto>(`${PILOTAGE}/references`));
  }

  async rapport(parametres: ParametresRapport, page: number): Promise<RapportCouts> {
    const recherche = requete({ ...versRecherche(parametres), page: String(page), taille: TAILLE });
    return versRapport(await this.http.lire<RapportCoutsDto>(`${RAPPORT}?${recherche}`));
  }

  async evolution(parametres: ParametresRapport, jusquAu: string, nombre: number): Promise<EvolutionCouts> {
    const recherche = requete({ rapport: parametres.rapport, periodicite: parametres.periodicite, jusquAu, nombre: String(nombre),
      ...(parametres.siteId === "" ? {} : { siteId: parametres.siteId }) });
    return versEvolution(await this.http.lire<EvolutionCoutsDto>(`${RAPPORT}/evolution?${recherche}`));
  }

  exporter(parametres: ParametresRapport, format: FormatExport): Promise<FichierTelecharge> {
    return this.http.telecharger(`${RAPPORT}/export.${format}?${requete(versRecherche(parametres))}`);
  }

  async tableauDeBord(choix: ChoixTableau): Promise<TableauDeBordPilotage> {
    const recherche = requete({ ...(choix.profil === null ? {} : { profil: choix.profil }),
      ...(choix.siteId === null ? {} : { siteId: choix.siteId }) });
    return versTableauDeBord(await this.http.lire<TableauDeBordPilotageDto>(`${PILOTAGE}/tableau-de-bord${recherche === "" ? "" : `?${recherche}`}`));
  }
}
