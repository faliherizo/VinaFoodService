import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { RepriseGateway } from "../../application/port/RepriseGateway";
import type { LigneLot, LotReprise, NouveauLot, PageListe, StatutLigne, TypeReprise } from "../../domaine/modele/Reprise";
import type { LigneLotDto, LotRepriseDto, PageDto, TypeRepriseDto } from "../dto/RepriseDto";
import { versLigne, versLot, versPage, versType } from "../mappeur/mappeurReprise";

const REPRISES = "/api/v1/integration/reprises";
const LOTS = `${REPRISES}/lots`;
const TAILLE = 10;
const CSV = "text/csv";

function requete(valeurs: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(valeurs).filter(([, valeur]) => valeur !== "")).toString();
}

function lot(id: string): string {
  return `${LOTS}/${encodeURIComponent(id)}`;
}

export class RepriseGatewayHttp implements RepriseGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerTypes(): Promise<readonly TypeReprise[]> {
    return (await this.http.lire<readonly TypeRepriseDto[]>(`${REPRISES}/types`)).map(versType);
  }

  telechargerGabarit(type: string): Promise<FichierTelecharge> {
    return this.http.telecharger(`${REPRISES}/types/${encodeURIComponent(type)}/gabarit`);
  }

  async listerLots(page: number): Promise<PageListe<LotReprise>> {
    const parametres = requete({ page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<LotRepriseDto>>(`${LOTS}?${parametres}`), versLot);
  }

  async lireLot(id: string): Promise<LotReprise> {
    return versLot(await this.http.lire<LotRepriseDto>(lot(id)));
  }

  async listerLignes(id: string, statut: StatutLigne | "", page: number): Promise<PageListe<LigneLot>> {
    const parametres = requete({ statut, page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<LigneLotDto>>(`${lot(id)}/lignes?${parametres}`), versLigne);
  }

  async deposerLot(nouveau: NouveauLot): Promise<LotReprise> {
    const parametres = requete({ type: nouveau.type, activer: nouveau.activer ? "true" : "false",
      dateOuverture: nouveau.dateOuverture });
    return versLot(await this.http.deposer<LotRepriseDto>(`${LOTS}?${parametres}`, nouveau.fichier, CSV));
  }

  async appliquerLot(id: string, version: number): Promise<LotReprise> {
    return versLot(await this.http.envoyer<LotRepriseDto>(`${lot(id)}/application`, undefined, version));
  }

  telechargerRapport(id: string): Promise<FichierTelecharge> {
    return this.http.telecharger(`${lot(id)}/rapport.csv`);
  }
}
