import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { CataloguesGateway } from "../../application/port/CataloguesGateway";
import type {
  Catalogue, ChangementDisponibilite, Correspondance, LibellesSaisis, ModificationValeur, NouveauCatalogue, NouvelleCorrespondance,
  NouvelleValeur, PageDe, ValeurCatalogue,
} from "../../domaine/modele/Catalogue";
import type { CatalogueDto } from "../dto/CatalogueDto";
import type { CorrespondanceDto } from "../dto/CorrespondanceDto";
import type { IdentifiantCreeDto } from "../dto/IdentifiantCreeDto";
import type { ReponsePagineeDto } from "../dto/ReponsePagineeDto";
import type { ValeurCatalogueDto } from "../dto/ValeurCatalogueDto";
import {
  versCorrespondance, versDemandeCatalogue, versDemandeCorrespondance, versDemandeModificationValeur, versDemandeValeur, versLibelles,
  versPage, versValeur,
} from "../mappeur/mappeurCatalogue";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";

const CATALOGUES = "/api/v1/referentiels/catalogues";
const TAILLE_MAXIMALE = 100;

function chemin(catalogue: string, suite: string): string {
  return `${CATALOGUES}/${encodeURIComponent(catalogue)}/${suite}`;
}

export class CataloguesGatewayHttp implements CataloguesGateway {
  constructor(private readonly http: ClientHttp) {}

  listerCatalogues(): Promise<readonly Catalogue[]> {
    return this.http.lire<readonly CatalogueDto[]>(CATALOGUES);
  }

  async creerCatalogue(nouveau: NouveauCatalogue): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(CATALOGUES, versDemandeCatalogue(nouveau))).id;
  }

  lireCatalogue(catalogue: string): Promise<Catalogue> {
    return this.http.lire<CatalogueDto>(`${CATALOGUES}/${encodeURIComponent(catalogue)}`);
  }

  async modifierCatalogue(catalogue: string, libelles: LibellesSaisis, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${CATALOGUES}/${encodeURIComponent(catalogue)}`, { libelles: versLibelles(libelles) }, version);
  }

  async listerValeurs(catalogue: string, page: number): Promise<PageDe<ValeurCatalogue>> {
    const dto = await this.http.lire<ReponsePagineeDto<ValeurCatalogueDto>>(
      `${chemin(catalogue, "valeurs")}?page=${String(page)}&taille=${String(TAILLE_PAGE)}`);
    return versPage(dto, versValeur);
  }

  async listerValeursEnVigueur(catalogue: string): Promise<readonly ValeurCatalogue[]> {
    const aujourdhui = new Date().toISOString().slice(0, 10);
    const dto = await this.http.lire<ReponsePagineeDto<ValeurCatalogueDto>>(
      `${chemin(catalogue, "valeurs")}?enVigueurLe=${aujourdhui}&taille=${String(TAILLE_MAXIMALE)}`);
    // Le filtre du serveur porte sur la période d'effet ; une valeur suspendue n'est pas proposée (MT-04 bis, H-6).
    return dto.elements.map(versValeur).filter((valeur) => valeur.estEnVigueur);
  }

  async creerValeur(catalogue: string, nouvelle: NouvelleValeur): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(chemin(catalogue, "valeurs"), versDemandeValeur(nouvelle))).id;
  }

  async modifierValeur(catalogue: string, valeur: string, modification: ModificationValeur): Promise<void> {
    await this.http.remplacer<unknown>(chemin(catalogue, `valeurs/${encodeURIComponent(valeur)}`),
      versDemandeModificationValeur(modification));
  }

  async changerDisponibilite(catalogue: string, valeur: string, changement: ChangementDisponibilite): Promise<void> {
    await this.http.envoyer<unknown>(chemin(catalogue, `valeurs/${encodeURIComponent(valeur)}/${changement}`));
  }

  async retirerValeur(catalogue: string, valeur: string, date: string): Promise<void> {
    await this.http.envoyer<unknown>(chemin(catalogue, `valeurs/${encodeURIComponent(valeur)}/retrait`), { date });
  }

  async listerCorrespondances(catalogue: string, page: number): Promise<PageDe<Correspondance>> {
    const dto = await this.http.lire<ReponsePagineeDto<CorrespondanceDto>>(
      `${chemin(catalogue, "correspondances")}?page=${String(page)}&taille=${String(TAILLE_PAGE)}`);
    return versPage(dto, versCorrespondance);
  }

  async creerCorrespondance(catalogue: string, nouvelle: NouvelleCorrespondance): Promise<string> {
    const reponse = await this.http.envoyer<IdentifiantCreeDto>(chemin(catalogue, "correspondances"),
      versDemandeCorrespondance(nouvelle));
    return reponse.id;
  }
}
