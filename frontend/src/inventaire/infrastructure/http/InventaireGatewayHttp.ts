import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { InventaireGateway } from "../../application/port/InventaireGateway";
import type {
  LigneBilan, LignePrise, Mouvement, PageListe, ParametresInventaire, Periode, PositionDenree, Prise, PriseResume, ReferencesInventaire,
  SaisieAjustement, SaisieComptage, SaisieParametres, SyntheseSite, ValeurSite,
} from "../../domaine/modele/Inventaire";
import type {
  IdentifiantDto, LigneBilanDto, LignePriseDto, MouvementDto, PageDto, ParametresInventaireDto, PositionDenreeDto, PriseDto,
  PriseResumeDto, ReferencesInventaireDto, SyntheseSiteDto, ValeurSiteDto,
} from "../dto/InventaireDto";
import {
  versDemandeAjustement, versDemandeComptage, versDemandeParametres, versLigneBilan, versLignePrise, versMouvement, versPage,
  versParametres, versPosition, versPrise, versPriseResume, versReferences, versSynthese, versValeurSite,
} from "../mappeur/mappeurInventaire";

const INVENTAIRE = "/api/v1/inventaire";
const TAILLE = 20;

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(parametres).filter(([, valeur]) => valeur !== "")).toString();
}

function site(siteId: string): string {
  return `${INVENTAIRE}/sites/${encodeURIComponent(siteId)}`;
}

function prise(priseId: string): string {
  return `${INVENTAIRE}/prises/${encodeURIComponent(priseId)}`;
}

function pagination(page: number): Readonly<Record<string, string>> {
  return { page: String(page), taille: String(TAILLE) };
}

export class InventaireGatewayHttp implements InventaireGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireReferences(): Promise<ReferencesInventaire> {
    return versReferences(await this.http.lire<ReferencesInventaireDto>(`${INVENTAIRE}/references`));
  }

  async lireParametres(): Promise<ParametresInventaire> {
    return versParametres(await this.http.lire<ParametresInventaireDto>(`${INVENTAIRE}/parametres`));
  }

  async remplacerParametres(saisie: SaisieParametres, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${INVENTAIRE}/parametres`, versDemandeParametres(saisie), version);
  }

  async listerValeurs(): Promise<readonly ValeurSite[]> {
    return (await this.http.lire<readonly ValeurSiteDto[]>(`${INVENTAIRE}/valeurs`)).map(versValeurSite);
  }

  async lireSynthese(siteId: string): Promise<SyntheseSite> {
    return versSynthese(await this.http.lire<SyntheseSiteDto>(site(siteId)));
  }

  async listerPositions(siteId: string, page: number): Promise<PageListe<PositionDenree>> {
    return versPage(await this.http.lire<PageDto<PositionDenreeDto>>(`${site(siteId)}/denrees?${requete(pagination(page))}`), versPosition);
  }

  async listerMouvements(siteId: string, periode: Periode, page: number): Promise<PageListe<Mouvement>> {
    const parametres = requete({ du: periode.du, au: periode.au, ...pagination(page) });
    return versPage(await this.http.lire<PageDto<MouvementDto>>(`${site(siteId)}/mouvements?${parametres}`), versMouvement);
  }

  async lireBilan(siteId: string, periode: Periode, page: number): Promise<PageListe<LigneBilan>> {
    const parametres = requete({ du: periode.du, au: periode.au, ...pagination(page) });
    return versPage(await this.http.lire<PageDto<LigneBilanDto>>(`${site(siteId)}/bilan?${parametres}`), versLigneBilan);
  }

  async ajuster(siteId: string, saisie: SaisieAjustement): Promise<string> {
    return (await this.http.envoyer<IdentifiantDto>(`${site(siteId)}/ajustements`, versDemandeAjustement(saisie))).id;
  }

  async listerPrises(siteId: string, page: number): Promise<PageListe<PriseResume>> {
    return versPage(await this.http.lire<PageDto<PriseResumeDto>>(`${site(siteId)}/prises?${requete(pagination(page))}`), versPriseResume);
  }

  async commencerPrise(siteId: string, periodiciteId: string): Promise<string> {
    return (await this.http.envoyer<IdentifiantDto>(`${site(siteId)}/prises`, { periodiciteId })).id;
  }

  async lirePrise(priseId: string): Promise<Prise> {
    return versPrise(await this.http.lire<PriseDto>(prise(priseId)));
  }

  async listerLignes(priseId: string, page: number): Promise<PageListe<LignePrise>> {
    return versPage(await this.http.lire<PageDto<LignePriseDto>>(`${prise(priseId)}/lignes?${requete(pagination(page))}`), versLignePrise);
  }

  async compter(priseId: string, denreeId: string, saisie: SaisieComptage): Promise<LignePrise> {
    return versLignePrise(await this.http.remplacer<LignePriseDto>(`${prise(priseId)}/lignes/${encodeURIComponent(denreeId)}`,
      versDemandeComptage(saisie)));
  }

  async terminerPrise(priseId: string): Promise<Prise> {
    return versPrise(await this.http.envoyer<PriseDto>(`${prise(priseId)}/terminer`));
  }
}
