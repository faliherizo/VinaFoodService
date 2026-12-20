package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Affectation datée d'un prestataire à un site (VF-45) : site, organisation partenaire, son nom, premier jour servi et fin (premier jour
 * qui ne l'est plus ; vide tant que l'affectation est ouverte).
 */
public record AffectationPrestataireVue(UUID siteId, UUID prestataireId, String nom, LocalDate debut, Optional<LocalDate> fin) {
}
