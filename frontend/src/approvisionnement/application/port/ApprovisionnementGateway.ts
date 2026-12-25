import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  Canal, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, SaisieAvenant, Site, Unite,
} from "../../domaine/modele/Commande";
import type {
  BonLivraison, FiltresReceptions, LieuStockage, MotifRetour, Reception, ReceptionResume, SaisieConstat, Substitut,
} from "../../domaine/modele/Reception";

/** Commandes aux fournisseurs (VF-09, EF-36, EF-37) : préparation depuis les besoins, ajustement, validation, bon PDF, canal d'envoi. */
export interface ApprovisionnementGateway {
  listerSites(): Promise<readonly Site[]>;
  /** Unités du tenant, pour nommer l'unité principale des besoins. */
  listerUnites(): Promise<readonly Unite[]>;
  /** Fournisseurs sous contrat qui desservent le site le jour donné. */
  listerFournisseurs(siteId: string, jour: string): Promise<readonly Fournisseur[]>;
  listerCommandes(filtres: FiltresCommandes, page: number): Promise<PageListe<CommandeResume>>;
  /** Rend l'identifiant de la commande préparée. */
  preparerCommande(preparation: Preparation): Promise<string>;
  lireCommande(id: string): Promise<Commande>;
  modifierQuantite(id: string, denreeId: string, quantite: number, version: number): Promise<void>;
  soumettreCommande(id: string, version: number): Promise<void>;
  validerCommande(id: string, version: number): Promise<void>;
  retournerCommande(id: string, commentaire: string, version: number): Promise<void>;
  /** Cycle de vie d'une commande envoyée (VF-92, ADR 0206), toujours sur la version lue. */
  confirmerCommande(id: string, version: number): Promise<void>;
  annulerCommande(id: string, motif: string, version: number): Promise<void>;
  /** Rend le numéro de l'avenant établi. */
  etablirAvenant(id: string, saisie: SaisieAvenant, version: number): Promise<number>;
  /** Renvoie le bon sur ses seuls canaux en échec. */
  renvoyerBon(id: string, version: number): Promise<void>;
  telechargerBon(id: string, langue: string): Promise<FichierTelecharge>;
  lireCanal(fournisseurId: string): Promise<Canal>;
  reglerCanal(fournisseurId: string, courriel: string, version: number): Promise<void>;
  /** Commandes envoyées visibles et état de leur réception (VF-10, EF-39 à EF-42). */
  listerReceptions(filtres: FiltresReceptions, page: number): Promise<PageListe<ReceptionResume>>;
  /** Motifs de retour du catalogue désigné par le tenant. */
  listerMotifsRetour(): Promise<readonly MotifRetour[]>;
  lireReception(commandeId: string): Promise<Reception>;
  commencerReception(commandeId: string, bon: BonLivraison): Promise<void>;
  constaterArticle(commandeId: string, denreeId: string, saisie: SaisieConstat, version: number): Promise<void>;
  /** `reliquatAttendu` : la réception est attestée et ce qui reste à livrer reste attendu (VF-91). */
  attesterReception(commandeId: string, version: number, reliquatAttendu: boolean): Promise<void>;
  /** Solde le reliquat attendu de la commande, avec un motif (VF-91). */
  solderReliquat(commandeId: string, motif: string, version: number): Promise<void>;
  /** Joint la photo d'une non-conformité au dernier constat de l'article (VF-91). */
  joindrePhotoConstat(commandeId: string, denreeId: string, fichier: Blob): Promise<void>;
  /** Contenu d'une photo de non-conformité, lu avec le jeton. */
  lirePhotoConstat(commandeId: string, photoId: string): Promise<Blob>;
  /** Lieux de stockage du site de la commande. */
  listerLieuxReception(commandeId: string): Promise<readonly LieuStockage[]>;
  /** Articles du fournisseur de la commande proposés en substitut, dont la denrée correspond à la recherche. */
  rechercherSubstituts(commandeId: string, recherche: string): Promise<readonly Substitut[]>;
}
