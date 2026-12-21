import type { FiltresAlertes } from "../../domaine/modele/Alerte";
import type { FiltresAnomalies } from "../../domaine/modele/Anomalie";
import type { ParametresRapport } from "../../domaine/modele/Rapport";
import type { ChoixTableau } from "../../domaine/modele/TableauDeBord";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesPilotage = {
  references: (locataire: string) => ["pilotage", locataire, "references"] as const,
  rapport: (locataire: string, parametres: ParametresRapport, page: number) =>
    ["pilotage", locataire, "rapports", parametres.rapport, parametres.periodicite, parametres.periodeA, parametres.periodeB,
      parametres.axe, parametres.siteId, page] as const,
  evolution: (locataire: string, parametres: ParametresRapport, jusquAu: string, nombre: number) =>
    ["pilotage", locataire, "evolutions", parametres.rapport, parametres.periodicite, parametres.siteId, jusquAu, nombre] as const,
  tableau: (locataire: string, choix: ChoixTableau) => ["pilotage", locataire, "tableau-de-bord", choix.profil, choix.siteId] as const,
  /** Préfixe de toutes les lectures d'alertes du tenant, invalidées après un accusé. */
  alertes: (locataire: string) => ["pilotage", locataire, "alertes"] as const,
  pageAlertes: (locataire: string, filtres: FiltresAlertes, page: number, taille: number) =>
    ["pilotage", locataire, "alertes", "liste", filtres.siteId, filtres.type, filtres.gravite, filtres.etat, page, taille] as const,
  parametresAlertes: (locataire: string) => ["pilotage", locataire, "parametres-alertes"] as const,
  /** Mon abonnement, les abonnements des rôles et mes avis, sous le préfixe des alertes (relus après un accusé). */
  mesAbonnements: (locataire: string) => ["pilotage", locataire, "alertes", "abonnements", "moi"] as const,
  abonnementsRoles: (locataire: string) => ["pilotage", locataire, "alertes", "abonnements", "roles"] as const,
  avis: (locataire: string) => ["pilotage", locataire, "alertes", "avis"] as const,
  pageAvis: (locataire: string, page: number, taille: number) => ["pilotage", locataire, "alertes", "avis", page, taille] as const,
  /** Compteur de l'en-tête, sous le préfixe des avis : relu après « Marquer comme lu » (VF-56). */
  avisNonLus: (locataire: string) => ["pilotage", locataire, "alertes", "avis", "non-lus"] as const,
  /** Canal de mes avis et plafond des courriels (VF-59) : hors du préfixe des avis, que « Marquer comme lu » invalide. */
  canalAvis: (locataire: string) => ["pilotage", locataire, "canal-avis"] as const,
  plafondCourriels: (locataire: string) => ["pilotage", locataire, "plafond-courriels"] as const,
  denreesAlertes: (locataire: string, texte: string) => ["pilotage", locataire, "parametres-alertes", "denrees", texte] as const,
  /** Préfixe de toutes les lectures d'anomalies du tenant, invalidées après un traitement. */
  anomalies: (locataire: string) => ["pilotage", locataire, "anomalies"] as const,
  pageAnomalies: (locataire: string, filtres: FiltresAnomalies, page: number, taille: number) =>
    ["pilotage", locataire, "anomalies", "liste", filtres.siteId, filtres.type, filtres.etat, filtres.depuis, page, taille] as const,
  parametresAnomalies: (locataire: string) => ["pilotage", locataire, "parametres-anomalies"] as const,
};
