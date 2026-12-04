package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Affectation d'un partenaire à un site. {@code fin} (exclue) est nulle tant que l'affectation est ouverte ; seule une
 * affectation ouverte se termine. {@code etat} : {@code A_VENIR}, {@code EN_COURS} ou {@code TERMINEE} au jour de la lecture.
 */
public record AffectationReponse(UUID id, UUID installationId, LocalDate debut, LocalDate fin, String etat, boolean estOuverte) {
}
