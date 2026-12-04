import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { TarificationGateway } from "../../application/port/TarificationGateway";
import type {
  Contrat, ContratDetail, FiltresListes, LignePrix, ListePrix, ListePrixDetail, NouveauContrat, NouveauPrixConvenu, NouvelleListe,
  PageListe, ParametresTarification, References, ResultatChargement, ResumeQuarantaine, StatutLigne,
} from "../../domaine/modele/Tarification";
import type {
  ContratDto, IdentifiantCreeDto, LignePrixDto, ListePrixDto, PageDto, ParametresDto, ReferencesDto, ResultatChargementDto,
  ResumeQuarantaineDto,
} from "../dto/TarificationDto";
import {
  versContrat, versContratDetail, versDemandeContrat, versDemandePrixConvenu, versLigne, versListe, versListeDetail, versNombre, versPage,
  versReferences,
} from "../mappeur/mappeurTarification";

const TARIFICATION = "/api/v1/tarification";
const LISTES = `${TARIFICATION}/listes-prix`;
const CONTRATS = `${TARIFICATION}/contrats`;
const TAILLE = 10;
const CSV = "text/csv";

function requete(valeurs: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(valeurs).filter(([, valeur]) => valeur !== "")).toString();
}

function liste(id: string): string {
  return `${LISTES}/${encodeURIComponent(id)}`;
}

function ligne(id: string, numero: number): string {
  return `${liste(id)}/lignes/${String(numero)}`;
}

function contrat(id: string): string {
  return `${CONTRATS}/${encodeURIComponent(id)}`;
}

export class TarificationGatewayHttp implements TarificationGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireReferences(): Promise<References> {
    return versReferences(await this.http.lire<ReferencesDto>(`${TARIFICATION}/references`));
  }

  async lireParametres(): Promise<ParametresTarification> {
    const dto = await this.http.lire<ParametresDto>(`${TARIFICATION}/parametres`);
    return { seuilVariation: dto.seuilVariation, version: dto.version };
  }

  async remplacerParametres(seuilVariation: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${TARIFICATION}/parametres`, { seuilVariation: versNombre(seuilVariation) }, version);
  }

  lireResumeQuarantaine(): Promise<ResumeQuarantaine> {
    return this.http.lire<ResumeQuarantaineDto>(`${TARIFICATION}/quarantaine`);
  }

  async chargerListe(nouvelle: NouvelleListe): Promise<ResultatChargement> {
    const parametres = requete({ fournisseurId: nouvelle.fournisseurId, enVigueurLe: nouvelle.enVigueurLe });
    return this.http.deposer<ResultatChargementDto>(`${LISTES}?${parametres}`, nouvelle.fichier, CSV);
  }

  async listerListes(filtres: FiltresListes, page: number): Promise<PageListe<ListePrix>> {
    const parametres = requete({ fournisseurId: filtres.fournisseurId, quarantaine: filtres.quarantaine ? "true" : "",
      page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<ListePrixDto>>(`${LISTES}?${parametres}`), versListe);
  }

  async lireListe(id: string): Promise<ListePrixDetail> {
    return versListeDetail(await this.http.lire<ListePrixDto>(liste(id)));
  }

  async listerLignes(id: string, statut: StatutLigne | "", page: number): Promise<PageListe<LignePrix>> {
    const parametres = requete({ statut, page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<LignePrixDto>>(`${liste(id)}/lignes?${parametres}`), versLigne);
  }

  async accepterLigne(id: string, numero: number, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${ligne(id, numero)}/acceptation`, undefined, version);
  }

  async rejeterLigne(id: string, numero: number, motif: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${ligne(id, numero)}/rejet`, { motif }, version);
  }

  async listerContrats(fournisseurId: string, page: number): Promise<PageListe<Contrat>> {
    const parametres = requete({ fournisseurId, page: String(page), taille: String(TAILLE) });
    return versPage(await this.http.lire<PageDto<ContratDto>>(`${CONTRATS}?${parametres}`), versContrat);
  }

  async creerContrat(nouveau: NouveauContrat): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(CONTRATS, versDemandeContrat(nouveau))).id;
  }

  async lireContrat(id: string): Promise<ContratDetail> {
    return versContratDetail(await this.http.lire<ContratDto>(contrat(id)));
  }

  async ajouterPrixConvenu(id: string, saisie: NouveauPrixConvenu, version: number): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${contrat(id)}/prix-convenus`, versDemandePrixConvenu(saisie), version)).id;
  }
}
