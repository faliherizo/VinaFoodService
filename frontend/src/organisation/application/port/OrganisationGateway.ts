import type {
  DesignationCatalogues, Installation, LieuStockage, ModificationInstallation, NouveauLieuStockage, NouvelleInstallation, NouvelleStructure,
  ParametresOrganisation, Region, TypeStructure,
} from "../../domaine/modele/Installation";

/** Structure du tenant : régions, sites et lieux de stockage (référentiels bornés). */
export interface OrganisationGateway {
  listerInstallations(): Promise<readonly Installation[]>;
  /** Types de site du catalogue désigné, retirés compris (un site peut en porter un). */
  listerTypes(): Promise<readonly TypeStructure[]>;
  /** Types de lieu de stockage du catalogue désigné, retirés compris. */
  listerTypesLieux(): Promise<readonly TypeStructure[]>;
  lireParametres(): Promise<ParametresOrganisation>;
  designerCatalogues(designation: DesignationCatalogues): Promise<void>;
  creerInstallation(nouvelle: NouvelleInstallation): Promise<string>;
  /** Un site et sa version courante (relu après une modification concurrente). */
  lireInstallation(installation: string): Promise<Installation>;
  /** Remplace le réglage du site sur la version lue (`If-Match`, ADR 0040) : 409 nommant l'auteur, 428 sans version. */
  modifierInstallation(installation: string, modification: ModificationInstallation, version: number): Promise<void>;
  fermerInstallation(installation: string, date: string): Promise<void>;
  listerLieuxStockage(installation: string): Promise<readonly LieuStockage[]>;
  ouvrirLieuStockage(installation: string, nouveau: NouveauLieuStockage): Promise<string>;
  listerRegions(): Promise<readonly Region[]>;
  creerRegion(nouvelle: NouvelleStructure): Promise<string>;
}
