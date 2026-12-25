package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Affectation datée d'un prestataire à un site (VF-45, VF-98) : premier jour servi et fin facultative — premier jour qui ne l'est
 * plus.
 */
public record AffectationPrestataire(UUID site, UUID prestataire, LocalDate debut, Optional<LocalDate> fin) {

    public AffectationPrestataire {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(prestataire, "prestataire");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        if (fin.filter(jour -> !jour.isAfter(debut)).isPresent()) {
            throw new IllegalArgumentException("Une affectation finit après son premier jour");
        }
    }

    /** L'affectation dessert-elle le site ce jour-là ? */
    public boolean couvre(LocalDate jour) {
        return !jour.isBefore(debut) && fin.map(jour::isBefore).orElse(true);
    }
}
