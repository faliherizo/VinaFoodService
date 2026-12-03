import type {
  Catalogue, ChangementDisponibilite, Correspondance, LibellesSaisis, ModificationValeur, NouveauCatalogue, NouvelleCorrespondance,
  NouvelleValeur, PageDe, ValeurCatalogue,
} from "../../domaine/modele/Catalogue";

/** Catalogues du tenant (référentiel borné), leurs valeurs et leurs correspondances (paginées côté serveur). */
export interface CataloguesGateway {
  listerCatalogues(): Promise<readonly Catalogue[]>;
  creerCatalogue(nouveau: NouveauCatalogue): Promise<string>;
  /** Version courante d'un catalogue (EF-03) : relue après une édition concurrente. */
  lireCatalogue(catalogue: string): Promise<Catalogue>;
  /** Remplace les libellés d'un catalogue sur la version lue ; son code ne change pas (MT-04 bis, EF-03). */
  modifierCatalogue(catalogue: string, libelles: LibellesSaisis, version: number): Promise<void>;
  listerValeurs(catalogue: string, page: number): Promise<PageDe<ValeurCatalogue>>;
  /** Valeurs proposées aujourd'hui (en vigueur, non suspendues ; 100 au plus) : cibles possibles d'une correspondance. */
  listerValeursEnVigueur(catalogue: string): Promise<readonly ValeurCatalogue[]>;
  creerValeur(catalogue: string, nouvelle: NouvelleValeur): Promise<string>;
  modifierValeur(catalogue: string, valeur: string, modification: ModificationValeur): Promise<void>;
  retirerValeur(catalogue: string, valeur: string, date: string): Promise<void>;
  /** Suspend ou réactive une valeur (MT-04 bis) : réversible, distinct du retrait. */
  changerDisponibilite(catalogue: string, valeur: string, changement: ChangementDisponibilite): Promise<void>;
  listerCorrespondances(catalogue: string, page: number): Promise<PageDe<Correspondance>>;
  creerCorrespondance(catalogue: string, nouvelle: NouvelleCorrespondance): Promise<string>;
}
