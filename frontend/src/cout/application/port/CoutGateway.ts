import type {
  Bornes, CoutRecette, FiltresCout, FournisseurSite, PageListe, ReferencesCout, SaisieBornes, Site,
} from "../../domaine/modele/Cout";

/** Coût de revient des recettes au site et à la date des prix (VF-06, EF-08, EF-10, EF-12) et bornes des intervalles. */
export interface CoutGateway {
  listerSites(): Promise<readonly Site[]>;
  /** Types de plat et unités du tenant, pour nommer les identifiants rendus par le coût. */
  lireReferences(): Promise<ReferencesCout>;
  /** `date` vide : le jour du serveur. */
  listerFournisseurs(siteId: string, date: string): Promise<readonly FournisseurSite[]>;
  listerCouts(filtres: FiltresCout, page: number): Promise<PageListe<CoutRecette>>;
  listerBornes(): Promise<readonly Bornes[]>;
  /** Remplace les bornes sur la version lue (`0` : type jamais borné) ; une version dépassée est refusée (409). */
  remplacerBornes(typePlatId: string, saisie: SaisieBornes, version: number): Promise<void>;
}
