import type {
  AbonnementsRoles, AccuseAlerte, CanalAvis, ChoixCanalAvis, CibleAbonnement, DenreeAlerte, FiltresAlertes, MesAbonnements, PageAlertes,
  PageAvis, ParametresAlertes, PlafondCourriels, SaisieParametresAlertes,
} from "../../domaine/modele/Alerte";
import type {
  FiltresAnomalies, PageAnomalies, ParametresAnomalies, SaisieParametresAnomalies, TraitementAnomalie,
} from "../../domaine/modele/Anomalie";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { EvolutionCouts, FormatExport, ParametresRapport, RapportCouts, ReferencesPilotage } from "../../domaine/modele/Rapport";
import type { ChoixTableau, TableauDeBordPilotage } from "../../domaine/modele/TableauDeBord";

/**
 * Rapports de coûts (VF-24 ; EF-13 à EF-16) : périodes, consolidation, comparaison, évolution et attribution, exports ; tableaux
 * de bord par profil (VF-25 ; EF-60) ; alertes métier et leurs paramètres (VF-14 ; EF-47) ; anomalies de saisie (VF-31 ; EF-63).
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
  /** Page d'alertes filtrées, de la plus grave à la moins grave. */
  alertes(filtres: FiltresAlertes, page: number, taille: number): Promise<PageAlertes>;
  /** Accusé d'une alerte (ajout seul). */
  accuser(accuse: AccuseAlerte): Promise<void>;
  parametresAlertes(): Promise<ParametresAlertes>;
  /** Remplacement sur la version lue (If-Match) ; 409 si elle est dépassée. */
  remplacerParametresAlertes(saisie: SaisieParametresAlertes, version: number): Promise<void>;
  /** Denrées actives dont le nom ou le code contient le texte, pour un niveau critique. */
  denreesAlertes(texte: string): Promise<readonly DenreeAlerte[]>;
  /** Mon abonnement aux alertes et, site par site, les types que je peux suivre (VF-50). */
  mesAbonnements(): Promise<MesAbonnements>;
  /** Remplace toutes mes cibles ; aucune : je me désabonne. */
  remplacerMesAbonnements(cibles: readonly CibleAbonnement[]): Promise<void>;
  /** Rôles du tenant et leurs cibles (configuration des alertes). */
  abonnementsRoles(): Promise<AbonnementsRoles>;
  remplacerAbonnementsRole(roleId: string, cibles: readonly CibleAbonnement[]): Promise<void>;
  /** Mes avis d'alertes, du plus récent au plus ancien, et le nombre de non lus. */
  mesAvis(page: number, taille: number): Promise<PageAvis>;
  marquerAvisLu(id: string): Promise<void>;
  /** Nombre de mes avis non lus, pour l'en-tête de l'application (VF-56). */
  avisNonLus(): Promise<number>;
  /**
   * Suit le nombre de mes avis non lus, poussé à chaque avis émis ou lu (VF-77, ADR 0194) : chaque nombre reçu est rendu à `surNombre`.
   * Se résout quand le serveur ferme le flux, se rejette sur un refus ou une coupure ; `signal` l'interrompt.
   */
  suivreAvisNonLus(surNombre: (nombre: number) => void, signal: AbortSignal): Promise<void>;
  /** Canal de mes avis : adresse de mon compte, consentement au résumé par courriel, langue (VF-59). */
  canalAvis(): Promise<CanalAvis>;
  choisirCanalAvis(choix: ChoixCanalAvis): Promise<void>;
  /** Plafond quotidien des courriels d'avis par personne, fixé par le tenant (VF-59). */
  plafondCourriels(): Promise<PlafondCourriels>;
  fixerPlafondCourriels(plafondQuotidien: number): Promise<void>;
  /** Page d'anomalies filtrées, de la plus grave à la moins grave. */
  anomalies(filtres: FiltresAnomalies, page: number, taille: number): Promise<PageAnomalies>;
  /** Toutes les anomalies filtrées (mêmes filtres et même portée que la liste), en CSV mis en forme par le serveur (VF-83). */
  exporterAnomalies(filtres: FiltresAnomalies): Promise<FichierTelecharge>;
  /** Traitement d'une anomalie (ajout seul). */
  traiterAnomalie(traitement: TraitementAnomalie): Promise<void>;
  /** Activation, seuil et fenêtre de chaque type d'anomalie (VF-39 ; EF-63). */
  parametresAnomalies(): Promise<ParametresAnomalies>;
  /** Remplacement sur la version lue (If-Match) ; 409 si elle est dépassée. */
  remplacerParametresAnomalies(saisie: SaisieParametresAnomalies, version: number): Promise<void>;
}
