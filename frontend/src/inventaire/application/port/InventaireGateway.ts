import type {
  Congelation, FiltreLots, Lot, ReferencesCongelation, SaisieCongelation, SaisieLot,
  LigneBilan, LignePrise, Mouvement, PageListe, ParametresInventaire, Periode, PositionDenree, Prise, PriseResume, ReferencesInventaire,
  SaisieAjustement, SaisieComptage, SaisieParametres, SyntheseSite, ValeurSite,
} from "../../domaine/modele/Inventaire";

/**
 * Inventaire des sites (VF-11, EF-31 à EF-33, EF-35) : valeur, théorique, mouvements en ajout seul, bilan, ajustements motivés et
 * prises d'inventaire. Un site hors de la portée rend 404 (`inventaire.site.introuvable`).
 */
export interface InventaireGateway {
  lireReferences(): Promise<ReferencesInventaire>;
  lireParametres(): Promise<ParametresInventaire>;
  /** Sur la version lue (`0` : jamais enregistrés) ; une version dépassée est refusée (409). */
  remplacerParametres(saisie: SaisieParametres, version: number): Promise<void>;
  /** Sites de la portée, chacun avec la valeur de son inventaire. */
  listerValeurs(): Promise<readonly ValeurSite[]>;
  lireSynthese(siteId: string): Promise<SyntheseSite>;
  listerPositions(siteId: string, page: number): Promise<PageListe<PositionDenree>>;
  listerMouvements(siteId: string, periode: Periode, page: number): Promise<PageListe<Mouvement>>;
  lireBilan(siteId: string, periode: Periode, page: number): Promise<PageListe<LigneBilan>>;
  /** Rend l'identifiant du mouvement ajouté. */
  ajuster(siteId: string, saisie: SaisieAjustement): Promise<string>;
  listerPrises(siteId: string, page: number): Promise<PageListe<PriseResume>>;
  /** Rend l'identifiant de la prise commencée ; une seule prise en cours par site (409). */
  commencerPrise(siteId: string, periodiciteId: string): Promise<string>;
  lirePrise(priseId: string): Promise<Prise>;
  listerLignes(priseId: string, page: number): Promise<PageListe<LignePrise>>;
  compter(priseId: string, denreeId: string, saisie: SaisieComptage): Promise<LignePrise>;
  terminerPrise(priseId: string): Promise<Prise>;
  /**
   * Lots du site restants, du premier périmé (VF-12, EF-34) ; `aEcheance` : ceux qui approchent de leur échéance ou l'ont passée ;
   * `numero` : ceux dont le numéro de lot du fournisseur le contient (VF-55).
   */
  listerLots(siteId: string, filtre: FiltreLots, page: number): Promise<PageListe<Lot>>;
  /** Inscrit en lot une partie du stock hors lot ; rend l'identifiant du lot. */
  inscrireLot(siteId: string, saisie: SaisieLot): Promise<string>;
  lireReferencesCongelation(siteId: string): Promise<ReferencesCongelation>;
  /** Registre de congélation (EF-44) par date limite croissante ; `tout` : retirés compris. */
  listerCongelations(siteId: string, tout: boolean, page: number): Promise<PageListe<Congelation>>;
  /** Rend l'identifiant de l'inscription. */
  congeler(siteId: string, saisie: SaisieCongelation): Promise<string>;
  /** Sort des portions d'un surplus congelé ; une denrée se consomme par les mouvements (409). */
  retirerCongelation(congelationId: string, quantite: string): Promise<void>;
}
