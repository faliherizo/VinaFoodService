import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { SynchronisationGateway } from "../../application/port/SynchronisationGateway";
import type {
  OperationLocale, PaquetSite, ResultatSynchronisation, SiteSynchronisable,
} from "../../domaine/modele/Synchronisation";
import type { PaquetSiteDto, ResultatSynchronisationDto, SiteSynchronisableDto } from "../dto/SynchronisationDto";

const RACINE = "/api/v1/synchronisation";
const STATUTS = new Set(["APPLIQUEE", "DOUBLON", "CONFLIT", "REFUSEE"]);

function versCorps(operation: OperationLocale): unknown {
  const commun = { operationId: operation.id, type: operation.charge.type, saisieLe: operation.saisieLe };
  return operation.charge.type === "CONSTAT_RECEPTION" ? { ...commun, constat: operation.charge.constat }
    : { ...commun, compte: operation.charge.compte };
}

/** Un statut inconnu du client est traité comme un refus : la saisie n'est jamais tenue pour appliquée sans l'être. */
function versResultat(dto: ResultatSynchronisationDto): ResultatSynchronisation {
  const statut = STATUTS.has(dto.statut) ? dto.statut as ResultatSynchronisation["statut"] : "REFUSEE";
  return { operationId: dto.operationId, statut, code: dto.code, version: dto.version, conflit: dto.conflit };
}

export class SynchronisationGatewayHttp implements SynchronisationGateway {
  constructor(private readonly http: ClientHttp) {}

  async sites(): Promise<readonly SiteSynchronisable[]> {
    return (await this.http.lire<readonly SiteSynchronisableDto[]>(`${RACINE}/sites`)).map(({ id, nom }) => ({ id, nom }));
  }

  async telechargerPaquet(siteId: string): Promise<PaquetSite> {
    const dto = await this.http.lire<PaquetSiteDto>(`${RACINE}/sites/${encodeURIComponent(siteId)}/paquet`);
    return { site: dto.site, validite: dto.validite, receptions: dto.receptions, motifsRetour: dto.motifsRetour, prise: dto.prise };
  }

  async envoyerLot(operations: readonly OperationLocale[]): Promise<readonly ResultatSynchronisation[]> {
    const reponse = await this.http.envoyer<{ readonly resultats: readonly ResultatSynchronisationDto[] }>(`${RACINE}/lots`,
      { operations: operations.map(versCorps) });
    return reponse.resultats.map(versResultat);
  }
}
