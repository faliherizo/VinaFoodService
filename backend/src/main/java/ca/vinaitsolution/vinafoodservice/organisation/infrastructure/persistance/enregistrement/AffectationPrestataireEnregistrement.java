package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.enregistrement;

import java.time.LocalDate;
import java.util.UUID;

/** Affectation d'un prestataire à un site, avec son nom ; {@code fin} nulle tant qu'elle est ouverte. */
public record AffectationPrestataireEnregistrement(UUID siteId, UUID prestataireId, String nom, LocalDate debut, LocalDate fin) {
}
