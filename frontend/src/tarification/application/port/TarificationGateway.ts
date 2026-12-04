import type {
  Contrat, ContratDetail, FiltresListes, LignePrix, ListePrix, ListePrixDetail, NouveauContrat, NouveauPrixConvenu, NouvelleListe,
  PageListe, ParametresTarification, References, ResultatChargement, ResumeQuarantaine, StatutLigne,
} from "../../domaine/modele/Tarification";

/**
 * Prix des fournisseurs et contrats d'approvisionnement (VF-03, EF-09, EF-43). L'examen d'une ligne, le seuil et l'ajout d'un prix
 * convenu portent la version lue (`If-Match`, ADR 0040) : une version dépassée est refusée (409 nommant l'auteur).
 */
export interface TarificationGateway {
  lireReferences(): Promise<References>;
  lireParametres(): Promise<ParametresTarification>;
  remplacerParametres(seuilVariation: string, version: number): Promise<void>;
  lireResumeQuarantaine(): Promise<ResumeQuarantaine>;
  chargerListe(nouvelle: NouvelleListe): Promise<ResultatChargement>;
  listerListes(filtres: FiltresListes, page: number): Promise<PageListe<ListePrix>>;
  lireListe(id: string): Promise<ListePrixDetail>;
  /** Statut vide : toutes les lignes. */
  listerLignes(id: string, statut: StatutLigne | "", page: number): Promise<PageListe<LignePrix>>;
  accepterLigne(id: string, numero: number, version: number): Promise<void>;
  rejeterLigne(id: string, numero: number, motif: string, version: number): Promise<void>;
  /** Fournisseur vide : tous. */
  listerContrats(fournisseurId: string, page: number): Promise<PageListe<Contrat>>;
  creerContrat(nouveau: NouveauContrat): Promise<string>;
  lireContrat(id: string): Promise<ContratDetail>;
  ajouterPrixConvenu(id: string, saisie: NouveauPrixConvenu, version: number): Promise<string>;
}
