import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { ProductionGateway } from "../../application/port/ProductionGateway";
import type {
  CorrectionPerte, Denree, JourneeProduction, Mets, NouveauSurplus, NouvellePerte, PageListe, ParametresProduction, Perte,
  ReemploiSurplus, ReferencesProduction, ReglageProduction, SaisieProductionRepas, Site, Surplus,
} from "../../domaine/modele/Production";
import type { DemandeRecommandation, RecommandationRepas } from "../../domaine/modele/Recommandation";
import type {
  DenreeDto, IdentifiantCreeDto, JourneeProductionDto, MetsDto, PageDto, ParametresProductionDto, PerteDto, ReferencesProductionDto,
  SiteDto, SurplusDto,
} from "../dto/ProductionDto";
import type { RecommandationRepasDto } from "../dto/RecommandationDto";
import {
  versDemandeCorrection, versDemandeParametres, versDemandePerte, versDemandeProduction, versDemandeSurplus, versDenree, versJournee,
  versPage, versParametres, versPerte, versReferences, versSite, versSurplus,
} from "../mappeur/mappeurProduction";
import type { ReemploisDuJourDto } from "../dto/ReemploiDto";
import { versReemplois } from "../mappeur/mappeurReemploi";
import { versRecommandation } from "../mappeur/mappeurRecommandation";

const PRODUCTION = "/api/v1/production";
const SITES = "/api/v1/installations";
/** Réemplois publiés par le module menu (VF-19) : seul contrat partagé, traduit par `mappeurReemploi`. */
const REEMPLOIS = "/api/v1/menu/reemplois";
const QUANTITES = "/api/v1/prevision/quantites";
/** Taille des pages lues : celle des listes de l'interface. */
const TAILLE = "10";

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(parametres).toString();
}

export class ProductionGatewayHttp implements ProductionGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerSites(): Promise<readonly Site[]> {
    return (await this.http.lire<readonly SiteDto[]>(SITES)).map(versSite);
  }

  async references(siteId: string): Promise<ReferencesProduction> {
    return versReferences(await this.http.lire<ReferencesProductionDto>(`${PRODUCTION}/references?${requete({ siteId })}`));
  }

  async mets(page: number): Promise<PageListe<Mets>> {
    const dto = await this.http.lire<PageDto<MetsDto>>(`${PRODUCTION}/mets?${requete({ page: String(page), taille: TAILLE })}`);
    return versPage(dto, (mets) => ({ id: mets.id, nom: mets.nom }));
  }

  async denrees(texte: string): Promise<readonly Denree[]> {
    return (await this.http.lire<readonly DenreeDto[]>(`${PRODUCTION}/denrees?${requete({ texte })}`)).map(versDenree);
  }

  async journee(siteId: string, jour: string): Promise<JourneeProduction> {
    return versJournee(await this.http.lire<JourneeProductionDto>(`${PRODUCTION}/journee?${requete({ siteId, jour })}`));
  }

  async enregistrerProduction(saisie: SaisieProductionRepas): Promise<void> {
    await this.http.remplacer<unknown>(`${PRODUCTION}/productions`, versDemandeProduction(saisie));
  }

  async surplus(siteId: string, jour: string, page: number): Promise<PageListe<Surplus>> {
    const parametres = requete({ siteId, jour, page: String(page), taille: TAILLE });
    return versPage(await this.http.lire<PageDto<SurplusDto>>(`${PRODUCTION}/surplus?${parametres}`), versSurplus);
  }

  async enregistrerSurplus(nouveau: NouveauSurplus): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${PRODUCTION}/surplus`, versDemandeSurplus(nouveau))).id;
  }

  async pertes(siteId: string, jour: string, page: number): Promise<PageListe<Perte>> {
    const parametres = requete({ siteId, du: jour, au: jour, page: String(page), taille: TAILLE });
    return versPage(await this.http.lire<PageDto<PerteDto>>(`${PRODUCTION}/pertes?${parametres}`), versPerte);
  }

  async enregistrerPerte(nouvelle: NouvellePerte): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${PRODUCTION}/pertes`, versDemandePerte(nouvelle))).id;
  }

  async corrigerPerte(correction: CorrectionPerte): Promise<string> {
    const chemin = `${PRODUCTION}/pertes/${encodeURIComponent(correction.perteId)}/corrections`;
    return (await this.http.envoyer<IdentifiantCreeDto>(chemin, versDemandeCorrection(correction))).id;
  }

  async lireParametres(): Promise<ParametresProduction> {
    return versParametres(await this.http.lire<ParametresProductionDto>(`${PRODUCTION}/parametres`));
  }

  async remplacerParametres(reglage: ReglageProduction, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${PRODUCTION}/parametres`, versDemandeParametres(reglage), version);
  }

  async reemplois(siteId: string, jour: string): Promise<readonly ReemploiSurplus[]> {
    return versReemplois(await this.http.lire<ReemploisDuJourDto>(`${REEMPLOIS}?${requete({ siteId, jour })}`));
  }

  async recommandation(demande: DemandeRecommandation): Promise<RecommandationRepas> {
    const parametres = new URLSearchParams({ siteId: demande.siteId, typeRepasId: demande.typeRepasId, jour: demande.jour });
    demande.recettes.forEach((recette) => parametres.append("recettes", recette));
    return versRecommandation(await this.http.lire<RecommandationRepasDto>(`${QUANTITES}?${parametres.toString()}`));
  }
}
