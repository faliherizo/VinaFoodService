import type {
  DetailTransfert, ObjetTransferable, PageListe, ParametresFinance, ReferencesFinance, SaisieReception, SaisieTransfert, SensTransferts,
  Transfert, TransfertCree,
} from "../../domaine/modele/Finance";

/**
 * Transactions intersites (VF-23, EF-54) : transferts de denrées au coût moyen pondéré de l'émetteur, production centralisée au coût
 * de revient, approbation au-delà du seuil du tenant par une autre personne, réception et charge interne du bénéficiaire. Un site ou un
 * transfert hors de la portée rend 404 ; une version dépassée, 409.
 */
export interface FinanceGateway {
  lireReferences(): Promise<ReferencesFinance>;
  rechercherDenrees(texte: string): Promise<readonly ObjetTransferable[]>;
  listerMets(page: number): Promise<PageListe<ObjetTransferable>>;
  listerTransferts(siteId: string, sens: SensTransferts, page: number): Promise<PageListe<Transfert>>;
  lireTransfert(id: string): Promise<DetailTransfert>;
  envoyer(saisie: SaisieTransfert): Promise<TransfertCree>;
  approuver(id: string, version: number): Promise<void>;
  refuser(id: string, motif: string, version: number): Promise<void>;
  recevoir(id: string, saisie: SaisieReception, version: number): Promise<void>;
  lireParametres(): Promise<ParametresFinance>;
  /** `seuil` vide : aucun seuil ; sur la version lue (`0` : jamais enregistrés). */
  remplacerParametres(seuil: string, version: number): Promise<void>;
}
