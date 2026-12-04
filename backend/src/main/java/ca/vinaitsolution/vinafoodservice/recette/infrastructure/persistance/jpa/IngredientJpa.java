package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Ligne de {@code recette.ingredient} ; son rang est l'index de la liste. L'égalité compare la quantité par valeur
 * ({@code compareTo}) : 1,5 relu en 1,500 n'est pas une modification.
 */
@Embeddable
public class IngredientJpa {

    @Column(name = "denree_id", nullable = false)
    private UUID denreeId;

    @Column(nullable = false)
    private BigDecimal quantite;

    @Column(name = "unite_id", nullable = false)
    private UUID uniteId;

    @Column(name = "precision_saisie")
    private String precision;

    protected IngredientJpa() {
    }

    public IngredientJpa(UUID denreeId, BigDecimal quantite, UUID uniteId, String precision) {
        this.denreeId = denreeId;
        this.quantite = quantite;
        this.uniteId = uniteId;
        this.precision = precision;
    }

    public UUID denreeId() {
        return denreeId;
    }

    public BigDecimal quantite() {
        return quantite;
    }

    public UUID uniteId() {
        return uniteId;
    }

    public String precision() {
        return precision;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof IngredientJpa ligne && Objects.equals(denreeId, ligne.denreeId) && quantite.compareTo(ligne.quantite) == 0
                && Objects.equals(uniteId, ligne.uniteId) && Objects.equals(precision, ligne.precision);
    }

    @Override
    public int hashCode() {
        return Objects.hash(denreeId, quantite.stripTrailingZeros(), uniteId, precision);
    }
}
