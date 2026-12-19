import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  CommandeAFacturer, ControleHebdomadaire, Demande, DemandeCreee, DetailDemande, EtatDemande, FiltresControle, PageControle,
  ParametresControle, PieceJointe, ReferencesControle, ReponseFournisseur, SaisieDemande, SaisieFacture, SaisieParametresControle,
} from "../../domaine/modele/ControlePrix";

/**
 * Contrôle hebdomadaire des prix facturés (VF-21, EF-43) : lignes de facture comparées au prix convenu en vigueur à la livraison et
 * à la quantité reçue ; demandes de crédit ou de charge au fournisseur. Hors portée ou autre tenant : 404 ; version dépassée : 409.
 */
export interface ControlePrixGateway {
  lireReferences(): Promise<ReferencesControle>;
  lireControle(filtres: FiltresControle, page: number): Promise<ControleHebdomadaire>;
  lireCommande(numero: string): Promise<CommandeAFacturer>;
  saisirFacture(saisie: SaisieFacture): Promise<{ readonly id: string }>;
  /** `etat` vide : tous les états. */
  listerDemandes(etat: EtatDemande | "", page: number): Promise<PageControle<Demande>>;
  lireDemande(id: string): Promise<DetailDemande>;
  preparerDemande(saisie: SaisieDemande): Promise<DemandeCreee>;
  emettre(id: string, version: number): Promise<void>;
  consignerReponse(id: string, reponse: ReponseFournisseur, version: number): Promise<void>;
  constaterReglement(id: string, version: number): Promise<void>;
  lireParametres(): Promise<ParametresControle>;
  remplacerParametres(saisie: SaisieParametresControle, version: number): Promise<void>;
  /** Toutes les lignes contrôlées de la semaine filtrée, en CSV (VF-41). */
  exporterControle(filtres: FiltresControle): Promise<FichierTelecharge>;
  listerPiecesJointes(demandeId: string): Promise<readonly PieceJointe[]>;
  /** Corps brut du fichier ; le serveur juge le format par ses octets. */
  joindrePiece(demandeId: string, fichier: File): Promise<void>;
  telechargerPiece(demandeId: string, pieceId: string): Promise<FichierTelecharge>;
}
