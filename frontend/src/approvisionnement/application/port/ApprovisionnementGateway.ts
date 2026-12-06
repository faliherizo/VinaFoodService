import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  Canal, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, Site, Unite,
} from "../../domaine/modele/Commande";
import type { BonLivraison, FiltresReceptions, MotifRetour, Reception, ReceptionResume, SaisieConstat } from "../../domaine/modele/Reception";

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
  attesterReception(commandeId: string, version: number): Promise<void>;
}
