package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Cycle tel que listé ; {@code etat} : BROUILLON, EN_VALIDATION, APPROUVE, RETOURNE ou REMPLACE ; {@code numeroVersion} : 1 pour un
 * cycle créé, puis 2, 3… pour ses nouvelles versions (VF-90).
 */
public record CycleVue(UUID id, UUID siteId, String nom, int dureeJours, LocalDate debut, String etat, int numeroVersion) {
}
