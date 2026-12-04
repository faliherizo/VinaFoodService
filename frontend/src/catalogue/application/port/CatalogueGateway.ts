import type {
  Denree, DenreeResume, FiltresCatalogue, ModificationDenree, NouvelArticle, NouvelleDenree, PageListe, References, SaisieConversion,
  SaisieValeursNutritives,
} from "../../domaine/modele/Denree";

/**
 * Catalogue des denrées du tenant (VF-02, EF-29, EF-30). Toute écriture sur une denrée porte la version lue (`If-Match`,
 * ADR 0040) : une version dépassée est refusée (409 nommant l'auteur).
 */
export interface CatalogueGateway {
  lireReferences(): Promise<References>;
  listerDenrees(filtres: FiltresCatalogue, page: number): Promise<PageListe<DenreeResume>>;
  creerDenree(nouvelle: NouvelleDenree): Promise<string>;
  lireDenree(id: string): Promise<Denree>;
  modifierDenree(id: string, modification: ModificationDenree, version: number): Promise<void>;
  definirValeursNutritives(id: string, saisie: SaisieValeursNutritives, version: number): Promise<void>;
  definirConversions(id: string, conversions: readonly SaisieConversion[], version: number): Promise<void>;
  ajouterArticle(id: string, article: NouvelArticle, version: number): Promise<string>;
  retirerArticle(id: string, articleId: string, version: number): Promise<void>;
  retirerDenree(id: string, version: number): Promise<void>;
}
