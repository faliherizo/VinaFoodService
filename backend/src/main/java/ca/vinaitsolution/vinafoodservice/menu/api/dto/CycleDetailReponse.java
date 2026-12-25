package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Cycle, ses journées d'exception, sa version (aussi en {@code ETag}), ses repas composés, l'état de sa validation, sa place dans la
 * suite de ses versions et l'instant où ses règles ont été figées à l'approbation (VF-90 ; nul : contrôlé par les règles actives).
 */
public record CycleDetailReponse(UUID id, UUID siteId, String nom, int dureeJours, LocalDate debut, String etat,
                                 List<JourneeExceptionReponse> exceptions, long version, List<RepasReponse> repas,
                                 ValidationReponse validation, LigneeReponse lignee, Instant reglesFigeesLe) {

    /**
     * Numéro de version (1 pour un cycle créé), version précédente et sa création (sujet et nom affiché de la personne, instant ;
     * nuls pour une première version), version suivante (nulle s'il n'en a pas).
     */
    public record LigneeReponse(int numero, UUID precedenteId, String creeePar, String creeeParNom, Instant creeeLe,
                                UUID suivanteId) {
    }
}
