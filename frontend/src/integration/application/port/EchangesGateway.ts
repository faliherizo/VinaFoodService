import type {
  AvisDetail, AvisLivraison, ConnecteurFournisseur, Echange, EnvoiBon, EtatEnvoi, FournisseurConnectable, HotesAutorises, PageListe,
  ReglageConnecteur, ResultatTirage,
} from "../../domaine/modele/Echanges";

/**
 * Échanges fournisseurs (VF-28 ; EF-09, EF-37, EF-41) : connecteurs réglés sur la version lue (`If-Match`, ADR 0040), hôtes
 * autorisés, tirage des prix et essai de connexion, journal, envois de bons et avis de livraison.
 */
export interface EchangesGateway {
  listerProtocoles(): Promise<readonly string[]>;
  listerFournisseurs(): Promise<readonly FournisseurConnectable[]>;
  lireHotes(): Promise<HotesAutorises>;
  definirHotes(hotes: readonly string[], version: number): Promise<HotesAutorises>;
  listerConnecteurs(page: number): Promise<PageListe<ConnecteurFournisseur>>;
  /** `version` 0 : premier réglage du fournisseur. */
  reglerConnecteur(fournisseur: string, reglage: ReglageConnecteur, version: number): Promise<ConnecteurFournisseur>;
  tirerPrix(fournisseur: string): Promise<ResultatTirage>;
  tester(fournisseur: string): Promise<ResultatTirage>;
  /** Fournisseur vide : tous. */
  listerEchanges(fournisseur: string, page: number): Promise<PageListe<Echange>>;
  /** État vide : tous. */
  listerEnvois(etat: EtatEnvoi | "", page: number): Promise<PageListe<EnvoiBon>>;
  relancerEnvoi(id: string): Promise<void>;
  /** Numéro de commande vide : tous. */
  listerAvis(numeroCommande: string, page: number): Promise<PageListe<AvisLivraison>>;
  lireAvis(id: string): Promise<AvisDetail>;
}
