import type { ResultatTirage } from "../../domaine/modele/Echanges";
import type {
  ChargementComptable, ConnecteurFinancier, Correspondance, EnvoiComptable, EtatEnvoiComptable, LigneRejetee, ObjetInterne, PageListe,
  ProfilOData, ReglageFinancier, TypeChargement, TypeCorrespondance,
} from "../../domaine/modele/ConnecteurFinancier";

/**
 * Connecteur financier (VF-27 ; EF-56, ENF-04) : réglage sur la version lue (`If-Match`), essai, chargement à la demande,
 * correspondances, boîte d'envoi comptable et chargements avec leur quarantaine.
 */
export interface ConnecteurFinancierGateway {
  /** `null` : aucun connecteur réglé. */
  lireConnecteur(): Promise<ConnecteurFinancier | null>;
  listerProtocoles(): Promise<readonly string[]>;
  /** `version` 0 : premier réglage. */
  regler(reglage: ReglageFinancier, version: number): Promise<ConnecteurFinancier>;
  tester(): Promise<ResultatTirage>;
  /** `complet` : tout l'échange, sans repère `depuis`, pour reprendre les lignes mises en quarantaine (VF-41). */
  charger(type: TypeChargement, complet: boolean): Promise<ChargementComptable>;
  /** Type vide : tous. */
  listerCorrespondances(type: TypeCorrespondance | "", page: number): Promise<PageListe<Correspondance>>;
  definirCorrespondance(correspondance: Correspondance): Promise<void>;
  retirerCorrespondance(type: TypeCorrespondance, code: string): Promise<void>;
  listerObjets(type: TypeCorrespondance): Promise<readonly ObjetInterne[]>;
  /** État vide : tous. */
  listerEnvois(etat: EtatEnvoiComptable | "", page: number): Promise<PageListe<EnvoiComptable>>;
  relancerEnvoi(id: string): Promise<void>;
  listerChargements(page: number): Promise<PageListe<ChargementComptable>>;
  listerRejets(chargement: string, page: number): Promise<PageListe<LigneRejetee>>;
  /** Profil OData du connecteur (VF-47) ; version 0 : le défaut. */
  lireProfilOData(): Promise<ProfilOData>;
  remplacerProfilOData(profil: ProfilOData): Promise<ProfilOData>;
}
