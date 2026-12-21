import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FinanceGateway } from "../../application/port/FinanceGateway";
import type {
  DetailTransfert, LotTransfert, ObjetTransferable, PageListe, ParametresFinance, ReferencesFinance, SaisieReception, SaisieTransfert, SensTransferts,
  Transfert, TransfertCree,
} from "../../domaine/modele/Finance";
import type {
  LotTransfertDto, ObjetFinanceDto, PageDto, ParametresFinanceDto, ReferencesFinanceDto, TransfertCreeDto, TransfertDetailDto, TransfertDto,
} from "../dto/FinanceDto";
import {
  nombreSaisi, versCree, versDemandeReception, versDemandeTransfert, versDetail, versLot, versPage, versReferences, versTransfert,
} from "../mappeur/mappeurFinance";

const FINANCE = "/api/v1/finance";
const TRANSFERTS = `${FINANCE}/transferts`;
/** Taille des pages de transferts : celle des listes de l'interface. */
const TAILLE = "10";
/** Mets proposés à la production centralisée : la plus grande page permise. */
const TAILLE_METS = "100";

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(parametres).toString();
}

function chemin(id: string, action = ""): string {
  return `${TRANSFERTS}/${encodeURIComponent(id)}${action}`;
}

export class FinanceGatewayHttp implements FinanceGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireReferences(): Promise<ReferencesFinance> {
    return versReferences(await this.http.lire<ReferencesFinanceDto>(`${FINANCE}/references`));
  }

  async rechercherDenrees(texte: string): Promise<readonly ObjetTransferable[]> {
    return (await this.http.lire<readonly ObjetFinanceDto[]>(`${FINANCE}/denrees?${requete({ texte })}`)).map((denree) => ({ ...denree }));
  }

  async listerMets(page: number): Promise<PageListe<ObjetTransferable>> {
    const dto = await this.http.lire<PageDto<ObjetFinanceDto>>(`${FINANCE}/mets?${requete({ page: String(page), taille: TAILLE_METS })}`);
    return versPage(dto, (mets) => ({ ...mets }));
  }

  async listerTransferts(siteId: string, sens: SensTransferts, page: number): Promise<PageListe<Transfert>> {
    const parametres = requete({ siteId, sens, page: String(page), taille: TAILLE });
    return versPage(await this.http.lire<PageDto<TransfertDto>>(`${TRANSFERTS}?${parametres}`), versTransfert);
  }

  async lireTransfert(id: string): Promise<DetailTransfert> {
    return versDetail(await this.http.lire<TransfertDetailDto>(chemin(id)));
  }

  async envoyer(saisie: SaisieTransfert): Promise<TransfertCree> {
    return versCree(await this.http.envoyer<TransfertCreeDto>(TRANSFERTS, versDemandeTransfert(saisie)));
  }

  async approuver(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, "/approbation"), undefined, version);
  }

  async refuser(id: string, motif: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, "/refus"), { motif: motif.trim() === "" ? null : motif.trim() }, version);
  }

  async recevoir(id: string, saisie: SaisieReception, version: number): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, "/reception"), versDemandeReception(saisie), version);
  }

  async annuler(id: string, motif: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, "/annulation"), { motif: motif.trim() === "" ? null : motif.trim() }, version);
  }

  async listerLots(siteId: string, denreeId: string): Promise<readonly LotTransfert[]> {
    return (await this.http.lire<readonly LotTransfertDto[]>(`${FINANCE}/lots-transferables?${requete({ siteId, denreeId })}`)).map(versLot);
  }

  async lireParametres(): Promise<ParametresFinance> {
    return { ...(await this.http.lire<ParametresFinanceDto>(`${FINANCE}/parametres`)) };
  }

  async remplacerParametres(seuil: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${FINANCE}/parametres`, { seuilApprobation: nombreSaisi(seuil) }, version);
  }
}
