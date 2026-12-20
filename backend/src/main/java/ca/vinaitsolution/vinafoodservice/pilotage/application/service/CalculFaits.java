package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Calcul des faits d'un type de rapport comptable (VF-51, ADR 0179) : inscrit au registre de {@link CalculRapport} pour son type ; un
 * nouveau rapport s'ajoute par une inscription, sans toucher aux calculs existants.
 */
@FunctionalInterface
public interface CalculFaits {

    /** Faits des périodes A et B sur ces sites (ceux de la portée) ; toute lecture au-delà de sa borne est refusée. */
    CalculRapport.Faits expliques(LocataireId locataire, ParametresRapport parametres, Set<UUID> sites, LocalDate aujourdhui);
}
