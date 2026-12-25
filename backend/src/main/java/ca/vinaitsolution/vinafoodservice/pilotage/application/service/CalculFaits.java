package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Calcul des faits d'un type de rapport comptable (VF-51, ADR 0179) : inscrit au registre de {@link CalculRapport} pour son type ; un
 * nouveau rapport s'ajoute par une inscription, sans toucher aux calculs existants. Le calcul lit une tranche — ses sites, ses jours —
 * et {@link CalculRapport} attribue ses faits au prestataire de la tranche (VF-98, ADR 0207).
 */
@FunctionalInterface
public interface CalculFaits {

    /** Faits de la tranche, comptés en A ou en B ; toute lecture au-delà de sa borne est refusée. */
    CalculRapport.Faits lire(LocataireId locataire, LectureTranche lecture);
}
