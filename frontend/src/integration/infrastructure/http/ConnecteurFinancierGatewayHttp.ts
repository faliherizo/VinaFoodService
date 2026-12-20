import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { ConnecteurFinancierGateway } from "../../application/port/ConnecteurFinancierGateway";
import type { ResultatTirage } from "../../domaine/modele/Echanges";
import type {
  ChargementComptable, ConnecteurFinancier, Correspondance, EnvoiComptable, EtatEnvoiComptable, LigneRejetee, ObjetInterne, PageListe,
  ProfilOData, ReglageFinancier, TypeChargement, TypeCorrespondance,
} from "../../domaine/modele/ConnecteurFinancier";
import type {
  ChargementComptableDto, ConnecteurFinancierDto, CorrespondanceDto, EnvoiComptableDto, LigneRejeteeDto, ProfilODataDto,
} from "../dto/ConnecteurFinancierDto";
import type { ResultatEchangeDto } from "../dto/EchangesDto";
import type { PageDto } from "../dto/RepriseDto";
import {
  versChargementComptable, versConnecteurFinancier, versCorpsProfilOData, versCorrespondance, versEnvoiComptable, versLigneRejetee,
  versProfilOData,
} from "../mappeur/mappeurConnecteurFinancier";
import { versResultat } from "../mappeur/mappeurEchanges";
import { versPage } from "../mappeur/mappeurReprise";

const RACINE = "/api/v1/integration/financier";
const TAILLE = 10;
const CONNECTEUR_INTROUVABLE = 404;

function requete(valeurs: Readonly<Record<string, string>>, page?: number): string {
  const pagination = page === undefined ? {} : { page: String(page), taille: String(TAILLE) };
  return new URLSearchParams(Object.entries({ ...valeurs, ...pagination }).filter(([, valeur]) => valeur !== "")).toString();
}

/** Connecteur financier par l'API (VF-27). */
export class ConnecteurFinancierGatewayHttp implements ConnecteurFinancierGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireConnecteur(): Promise<ConnecteurFinancier | null> {
    try {
      return versConnecteurFinancier(await this.http.lire<ConnecteurFinancierDto>(`${RACINE}/connecteur`));
    } catch (erreur) {
      if (erreur instanceof ErreurApi && erreur.statut === CONNECTEUR_INTROUVABLE) return null;
      throw erreur;
    }
  }

  listerProtocoles(): Promise<readonly string[]> {
    return this.http.lire<readonly string[]>(`${RACINE}/protocoles`);
  }

  async regler(reglage: ReglageFinancier, version: number): Promise<ConnecteurFinancier> {
    return versConnecteurFinancier(await this.http.remplacer<ConnecteurFinancierDto>(`${RACINE}/connecteur`, reglage, version));
  }

  async tester(): Promise<ResultatTirage> {
    return versResultat(await this.http.envoyer<ResultatEchangeDto>(`${RACINE}/connecteur/test`));
  }

  async charger(type: TypeChargement, complet: boolean): Promise<ChargementComptable> {
    const parametres = requete({ type, complet: complet ? "true" : "" });
    return versChargementComptable(await this.http.envoyer<ChargementComptableDto>(`${RACINE}/chargements?${parametres}`));
  }

  async listerCorrespondances(type: TypeCorrespondance | "", page: number): Promise<PageListe<Correspondance>> {
    const chemin = `${RACINE}/correspondances?${requete({ type }, page)}`;
    return versPage(await this.http.lire<PageDto<CorrespondanceDto>>(chemin), versCorrespondance);
  }

  async definirCorrespondance(correspondance: Correspondance): Promise<void> {
    await this.http.remplacer<unknown>(`${RACINE}/correspondances`, correspondance);
  }

  retirerCorrespondance(type: TypeCorrespondance, code: string): Promise<void> {
    return this.http.supprimer(`${RACINE}/correspondances?${requete({ type, code })}`);
  }

  listerObjets(type: TypeCorrespondance): Promise<readonly ObjetInterne[]> {
    return this.http.lire<readonly ObjetInterne[]>(`${RACINE}/objets-internes?${requete({ type })}`);
  }

  async listerEnvois(etat: EtatEnvoiComptable | "", page: number): Promise<PageListe<EnvoiComptable>> {
    return versPage(await this.http.lire<PageDto<EnvoiComptableDto>>(`${RACINE}/envois?${requete({ etat }, page)}`), versEnvoiComptable);
  }

  async relancerEnvoi(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${RACINE}/envois/${encodeURIComponent(id)}/relance`);
  }

  async listerChargements(page: number): Promise<PageListe<ChargementComptable>> {
    const chemin = `${RACINE}/chargements?${requete({}, page)}`;
    return versPage(await this.http.lire<PageDto<ChargementComptableDto>>(chemin), versChargementComptable);
  }

  async listerRejets(chargement: string, page: number): Promise<PageListe<LigneRejetee>> {
    const chemin = `${RACINE}/chargements/${encodeURIComponent(chargement)}/rejets?${requete({}, page)}`;
    return versPage(await this.http.lire<PageDto<LigneRejeteeDto>>(chemin), versLigneRejetee);
  }

  async lireProfilOData(): Promise<ProfilOData> {
    return versProfilOData(await this.http.lire<ProfilODataDto>(`${RACINE}/connecteur/profil`));
  }

  async remplacerProfilOData(profil: ProfilOData): Promise<ProfilOData> {
    return versProfilOData(await this.http.remplacer<ProfilODataDto>(`${RACINE}/connecteur/profil`, versCorpsProfilOData(profil),
      profil.version));
  }
}
