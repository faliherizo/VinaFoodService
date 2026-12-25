package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Cycle tel que listé, avec son numéro de version (VF-90). */
public record CycleReponse(UUID id, UUID siteId, String nom, int dureeJours, LocalDate debut, String etat, int numeroVersion) {
}
