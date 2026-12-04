package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.LocalDate;
import java.util.UUID;

/** Cycle tel que listé ; {@code etat} : BROUILLON, VALIDE ou PUBLIE. */
public record CycleVue(UUID id, UUID siteId, String nom, int dureeJours, LocalDate debut, String etat) {
}
