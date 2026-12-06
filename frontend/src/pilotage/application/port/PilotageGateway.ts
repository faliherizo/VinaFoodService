import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { EvolutionCouts, FormatExport, ParametresRapport, RapportCouts, ReferencesPilotage } from "../../domaine/modele/Rapport";
import type { ChoixTableau, TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";

/**
 * Rapports de coûts (VF-24 ; EF-13 à EF-16) : périodes, consolidation, comparaison, évolution et attribution, exports ; tableaux
 * de bord par profil (VF-25 ; EF-60).
 */
export interface PilotageGateway {
  references(): Promise<ReferencesPilotage>;
  /** Une page des lignes consolidées ; le total et les facteurs portent sur toutes les lignes. */
  rapport(parametres: ParametresRapport, page: number): Promise<RapportCouts>;
  /** Les `nombre` périodes qui finissent par celle qui contient `jusquAu`, de la plus ancienne à la plus récente. */
  evolution(parametres: ParametresRapport, jusquAu: string, nombre: number): Promise<EvolutionCouts>;
  /** Le rapport entier, mis en forme par le serveur (CSV neutralisé, PDF balisé). */
  exporter(parametres: ParametresRapport, format: FormatExport): Promise<FichierTelecharge>;
  /** Tableau de bord du profil et du site choisis (nuls : choix du serveur). */
  tableauDeBord(choix: ChoixTableau): Promise<TableauDeBordPilotage>;
}
