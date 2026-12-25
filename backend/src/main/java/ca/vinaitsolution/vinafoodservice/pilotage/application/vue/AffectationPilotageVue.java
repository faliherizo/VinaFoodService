package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Affectation datée d'un prestataire à un site (couche anticorruption vers l'organisation, VF-98) : site, prestataire, son nom,
 * premier jour servi et fin facultative — premier jour qui ne l'est plus.
 */
public record AffectationPilotageVue(UUID siteId, UUID prestataireId, String nom, LocalDate debut, Optional<LocalDate> fin) {

    public AffectationPilotageVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(prestataireId, "prestataireId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }
}
