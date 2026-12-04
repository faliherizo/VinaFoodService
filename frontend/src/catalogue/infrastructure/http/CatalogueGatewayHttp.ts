import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { CatalogueGateway } from "../../application/port/CatalogueGateway";
import type {
  Denree, DenreeResume, FiltresCatalogue, ModificationDenree, NouvelArticle, NouvelleDenree, PageListe, References, SaisieConversion,
  SaisieValeursNutritives,
} from "../../domaine/modele/Denree";
import type { DenreeDto, IdentifiantCreeDto, PageDenreesDto, ReferencesDto } from "../dto/CatalogueDto";
import {
  versDemandeArticle, versDemandeConversions, versDemandeDenree, versDemandeModification, versDemandeValeursNutritives, versDenree,
  versPageDenrees, versReferences,
} from "../mappeur/mappeurCatalogue";

const CATALOGUE = "/api/v1/catalogue";
const DENREES = `${CATALOGUE}/denrees`;
const TAILLE = 10;

function denree(id: string): string {
  return `${DENREES}/${encodeURIComponent(id)}`;
}

/** Paramètres de la liste ; un filtre vide (ou la case décochée) n'est pas envoyé. */
function parametres(filtres: FiltresCatalogue, page: number): string {
  const valeurs: Readonly<Record<string, string>> = { recherche: filtres.recherche.trim(), categorieId: filtres.categorieId,
    allergeneId: filtres.allergeneId, inclureRetirees: filtres.inclureRetirees ? "true" : "", page: String(page), taille: String(TAILLE) };
  return new URLSearchParams(Object.entries(valeurs).filter(([, valeur]) => valeur !== "")).toString();
}

export class CatalogueGatewayHttp implements CatalogueGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireReferences(): Promise<References> {
    return versReferences(await this.http.lire<ReferencesDto>(`${CATALOGUE}/references`));
  }

  async listerDenrees(filtres: FiltresCatalogue, page: number): Promise<PageListe<DenreeResume>> {
    return versPageDenrees(await this.http.lire<PageDenreesDto>(`${DENREES}?${parametres(filtres, page)}`));
  }

  async creerDenree(nouvelle: NouvelleDenree): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(DENREES, versDemandeDenree(nouvelle))).id;
  }

  async lireDenree(id: string): Promise<Denree> {
    return versDenree(await this.http.lire<DenreeDto>(denree(id)));
  }

  async modifierDenree(id: string, modification: ModificationDenree, version: number): Promise<void> {
    await this.http.remplacer<unknown>(denree(id), versDemandeModification(modification), version);
  }

  async definirValeursNutritives(id: string, saisie: SaisieValeursNutritives, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${denree(id)}/valeurs-nutritives`, versDemandeValeursNutritives(saisie), version);
  }

  async definirConversions(id: string, conversions: readonly SaisieConversion[], version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${denree(id)}/conversions`, versDemandeConversions(conversions), version);
  }

  async ajouterArticle(id: string, article: NouvelArticle, version: number): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${denree(id)}/articles`, versDemandeArticle(article), version)).id;
  }

  async retirerArticle(id: string, articleId: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${denree(id)}/articles/${encodeURIComponent(articleId)}/retrait`, undefined, version);
  }

  async retirerDenree(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${denree(id)}/retrait`, undefined, version);
  }
}
