package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Ligne de {@code catalogue.nutriment_denree} (collection d'éléments de la denrée). L'égalité compare la quantité par sa valeur
 * (2.50 = 2.5) : une relecture de la base ne fait pas réécrire une ligne inchangée.
 */
@Embeddable
public class NutrimentDenreeJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(nullable = false)
    private String nutriment;

    @Column(nullable = false)
    private BigDecimal quantite;

    protected NutrimentDenreeJpa() {
    }

    public NutrimentDenreeJpa(UUID locataireId, String nutriment, BigDecimal quantite) {
        this.locataireId = locataireId;
        this.nutriment = nutriment;
        this.quantite = quantite;
    }

    public String nutriment() {
        return nutriment;
    }

    public BigDecimal quantite() {
        return quantite;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof NutrimentDenreeJpa ligne && Objects.equals(locataireId, ligne.locataireId)
                && Objects.equals(nutriment, ligne.nutriment) && quantite.compareTo(ligne.quantite) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(locataireId, nutriment, quantite.stripTrailingZeros());
    }
}
