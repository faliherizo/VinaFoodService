import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { EchangesGateway } from "../../application/port/EchangesGateway";
import type {
  AvisDetail, AvisLivraison, ConnecteurFournisseur, Echange, EnvoiBon, EtatEnvoi, FournisseurConnectable, HotesAutorises, PageListe,
  ReglageConnecteur, ResultatTirage,
} from "../../domaine/modele/Echanges";
import type { PageDto } from "../dto/RepriseDto";
import type { AvisDetailDto, AvisLivraisonDto, ConnecteurDto, EchangeDto, EnvoiBonDto, ResultatEchangeDto } from "../dto/EchangesDto";
import { versAvis, versConnecteur, versDetail, versEchange, versEnvoi, versResultat } from "../mappeur/mappeurEchanges";
import { versPage } from "../mappeur/mappeurReprise";

const RACINE = "/api/v1/integration";
const TAILLE = 10;

function requete(valeurs: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(valeurs).filter(([, valeur]) => valeur !== "")).toString();
}

function pagine(valeurs: Readonly<Record<string, string>>, page: number): string {
  return requete({ ...valeurs, page: String(page), taille: String(TAILLE) });
}

function connecteur(fournisseur: string): string {
  return `${RACINE}/fournisseurs/${encodeURIComponent(fournisseur)}/connecteur`;
}

export class EchangesGatewayHttp implements EchangesGateway {
  constructor(private readonly http: ClientHttp) {}

  listerProtocoles(): Promise<readonly string[]> {
    return this.http.lire<readonly string[]>(`${RACINE}/protocoles`);
  }

  listerFournisseurs(): Promise<readonly FournisseurConnectable[]> {
    return this.http.lire<readonly FournisseurConnectable[]>(`${RACINE}/fournisseurs-connectables`);
  }

  lireHotes(): Promise<HotesAutorises> {
    return this.http.lire<HotesAutorises>(`${RACINE}/hotes-autorises`);
  }

  definirHotes(hotes: readonly string[], version: number): Promise<HotesAutorises> {
    return this.http.remplacer<HotesAutorises>(`${RACINE}/hotes-autorises`, { hotes }, version);
  }

  async listerConnecteurs(page: number): Promise<PageListe<ConnecteurFournisseur>> {
    return versPage(await this.http.lire<PageDto<ConnecteurDto>>(`${RACINE}/connecteurs?${pagine({}, page)}`), versConnecteur);
  }

  async reglerConnecteur(fournisseur: string, reglage: ReglageConnecteur, version: number): Promise<ConnecteurFournisseur> {
    const corps = { protocole: reglage.protocole, adresse: reglage.adresse, secret: reglage.secret, capacites: reglage.capacites,
      frequenceHeures: reglage.frequenceHeures, actif: reglage.actif };
    return versConnecteur(await this.http.remplacer<ConnecteurDto>(connecteur(fournisseur), corps, version));
  }

  async tirerPrix(fournisseur: string): Promise<ResultatTirage> {
    return versResultat(await this.http.envoyer<ResultatEchangeDto>(`${connecteur(fournisseur)}/tirage`));
  }

  async tester(fournisseur: string): Promise<ResultatTirage> {
    return versResultat(await this.http.envoyer<ResultatEchangeDto>(`${connecteur(fournisseur)}/test`));
  }

  async listerEchanges(fournisseur: string, page: number): Promise<PageListe<Echange>> {
    return versPage(await this.http.lire<PageDto<EchangeDto>>(`${RACINE}/echanges?${pagine({ fournisseur }, page)}`), versEchange);
  }

  async listerEnvois(etat: EtatEnvoi | "", page: number): Promise<PageListe<EnvoiBon>> {
    return versPage(await this.http.lire<PageDto<EnvoiBonDto>>(`${RACINE}/envois-bons?${pagine({ etat }, page)}`), versEnvoi);
  }

  async relancerEnvoi(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/envois-bons/${encodeURIComponent(id)}/relance`);
  }

  async listerAvis(numeroCommande: string, page: number): Promise<PageListe<AvisLivraison>> {
    const chemin = `${RACINE}/avis-livraison?${pagine({ commande: numeroCommande }, page)}`;
    return versPage(await this.http.lire<PageDto<AvisLivraisonDto>>(chemin), versAvis);
  }

  async lireAvis(id: string): Promise<AvisDetail> {
    return versDetail(await this.http.lire<AvisDetailDto>(`${RACINE}/avis-livraison/${encodeURIComponent(id)}`));
  }
}
