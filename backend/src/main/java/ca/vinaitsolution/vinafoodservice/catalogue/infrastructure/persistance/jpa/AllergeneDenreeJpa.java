package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

/** Ligne de {@code catalogue.allergene_denree} (collection d'éléments de la denrée) ; {@code locataire_id} porté explicitement. */
@Embeddable
public class AllergeneDenreeJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(name = "allergene_id", nullable = false)
    private UUID allergeneId;

    @Column(nullable = false)
    private String presence;

    protected AllergeneDenreeJpa() {
    }

    public AllergeneDenreeJpa(UUID locataireId, UUID allergeneId, String presence) {
        this.locataireId = locataireId;
        this.allergeneId = allergeneId;
        this.presence = presence;
    }

    public UUID allergeneId() {
        return allergeneId;
    }

    public String presence() {
        return presence;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof AllergeneDenreeJpa ligne && Objects.equals(locataireId, ligne.locataireId)
                && Objects.equals(allergeneId, ligne.allergeneId) && Objects.equals(presence, ligne.presence);
    }

    @Override
    public int hashCode() {
        return Objects.hash(locataireId, allergeneId, presence);
    }
}
