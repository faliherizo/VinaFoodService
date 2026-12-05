import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { CoutGateway } from "../../application/port/CoutGateway";
import type {
  Bornes, CoutRecette, FiltresCout, FournisseurSite, PageListe, ReferencesCout, SaisieBornes, Site,
} from "../../domaine/modele/Cout";
import type { BornesDto, FournisseurSiteDto, PageCoutsDto, ReferencesRecetteDto, SiteDto } from "../dto/CoutDto";
import {
  versBornes, versDemandeBornes, versFournisseur, versPageCouts, versReferences, versSite,
} from "../mappeur/mappeurCout";

const COUTS = "/api/v1/couts";
const TAILLE = 20;

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(parametres).filter(([, valeur]) => valeur !== "")).toString();
}

export class CoutGatewayHttp implements CoutGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerSites(): Promise<readonly Site[]> {
    return (await this.http.lire<readonly SiteDto[]>("/api/v1/installations")).map(versSite);
  }

  async lireReferences(): Promise<ReferencesCout> {
    return versReferences(await this.http.lire<ReferencesRecetteDto>("/api/v1/recette/references"));
  }

  async listerFournisseurs(siteId: string, date: string): Promise<readonly FournisseurSite[]> {
    const parametres = requete({ date });
    const chemin = `${COUTS}/sites/${encodeURIComponent(siteId)}/fournisseurs`;
    return (await this.http.lire<readonly FournisseurSiteDto[]>(parametres === "" ? chemin : `${chemin}?${parametres}`)).map(versFournisseur);
  }

  async listerCouts(filtres: FiltresCout, page: number): Promise<PageListe<CoutRecette>> {
    const parametres = requete({ siteId: filtres.siteId, date: filtres.date, typePlatId: filtres.typePlatId, page: String(page),
      taille: String(TAILLE) });
    return versPageCouts(await this.http.lire<PageCoutsDto>(`${COUTS}/recettes?${parametres}`));
  }

  async listerBornes(): Promise<readonly Bornes[]> {
    return (await this.http.lire<readonly BornesDto[]>(`${COUTS}/intervalles`)).map(versBornes);
  }

  async remplacerBornes(typePlatId: string, saisie: SaisieBornes, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${COUTS}/intervalles/${encodeURIComponent(typePlatId)}`, versDemandeBornes(saisie), version);
  }
}
