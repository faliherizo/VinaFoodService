import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { LigneLot, LotReprise, NouveauLot, PageListe, StatutLigne, TypeReprise } from "../../domaine/modele/Reprise";

/**
 * Reprise des données (VF-29, EF-59) : gabarits par type, lots validés sans rien écrire, appliqués ou rejoués sur la version lue
 * (`If-Match`, ADR 0040), rapport d'erreurs ligne par ligne.
 */
export interface RepriseGateway {
  listerTypes(): Promise<readonly TypeReprise[]>;
  telechargerGabarit(type: string): Promise<FichierTelecharge>;
  listerLots(page: number): Promise<PageListe<LotReprise>>;
  lireLot(id: string): Promise<LotReprise>;
  /** Statut vide : toutes les lignes. */
  listerLignes(id: string, statut: StatutLigne | "", page: number): Promise<PageListe<LigneLot>>;
  deposerLot(nouveau: NouveauLot): Promise<LotReprise>;
  appliquerLot(id: string, version: number): Promise<LotReprise>;
  telechargerRapport(id: string): Promise<FichierTelecharge>;
}
