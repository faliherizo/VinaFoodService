package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Ligne de {@code catalogue.conversion_unite} (collection d'éléments de la denrée) ; facteur comparé par sa valeur. */
@Embeddable
public class ConversionUniteJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(name = "unite_id", nullable = false)
    private UUID uniteId;

    @Column(nullable = false)
    private BigDecimal facteur;

    protected ConversionUniteJpa() {
    }

    public ConversionUniteJpa(UUID locataireId, UUID uniteId, BigDecimal facteur) {
        this.locataireId = locataireId;
        this.uniteId = uniteId;
        this.facteur = facteur;
    }

    public UUID uniteId() {
        return uniteId;
    }

    public BigDecimal facteur() {
        return facteur;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof ConversionUniteJpa ligne && Objects.equals(locataireId, ligne.locataireId)
                && Objects.equals(uniteId, ligne.uniteId) && facteur.compareTo(ligne.facteur) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(locataireId, uniteId, facteur.stripTrailingZeros());
    }
}
