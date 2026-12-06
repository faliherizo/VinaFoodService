import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  Canal, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, Site, Unite,
} from "../../domaine/modele/Commande";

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
}
