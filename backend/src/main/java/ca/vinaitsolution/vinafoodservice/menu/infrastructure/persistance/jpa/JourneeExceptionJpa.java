package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

/** Ligne de {@code menu.journee_exception} (collection d'éléments du cycle) ; {@code locataire_id} porté explicitement. */
@Embeddable
public class JourneeExceptionJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(name = "jour", nullable = false)
    private int jour;

    @Column(name = "journee_thematique_id", nullable = false)
    private UUID journeeThematiqueId;

    protected JourneeExceptionJpa() {
    }

    public JourneeExceptionJpa(UUID locataireId, int jour, UUID journeeThematiqueId) {
        this.locataireId = locataireId;
        this.jour = jour;
        this.journeeThematiqueId = journeeThematiqueId;
    }

    public int jour() {
        return jour;
    }

    public UUID journeeThematiqueId() {
        return journeeThematiqueId;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof JourneeExceptionJpa ligne && Objects.equals(locataireId, ligne.locataireId) && jour == ligne.jour
                && Objects.equals(journeeThematiqueId, ligne.journeeThematiqueId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(locataireId, jour, journeeThematiqueId);
    }
}
