package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Ligne de {@code recette.substitut} (EF-02) : le substitut de rang {@code ordre} de l'ingrédient de rang {@code rang}, sa denrée et
 * sa quantité. L'égalité compare la quantité par valeur ({@code compareTo}) : 1,5 relu en 1,500 n'est pas une modification.
 */
@Embeddable
public class SubstitutJpa {

    @Column(nullable = false)
    private int rang;

    @Column(nullable = false)
    private int ordre;

    @Column(name = "denree_id", nullable = false)
    private UUID denreeId;

    @Column(nullable = false)
    private BigDecimal quantite;

    @Column(name = "unite_id", nullable = false)
    private UUID uniteId;

    /** Position du substitut : rang de l'ingrédient et ordre parmi ses substituts. */
    public record Position(int rang, int ordre) {
    }

    protected SubstitutJpa() {
    }

    public SubstitutJpa(Position position, UUID denreeId, BigDecimal quantite, UUID uniteId) {
        this.rang = position.rang();
        this.ordre = position.ordre();
        this.denreeId = denreeId;
        this.quantite = quantite;
        this.uniteId = uniteId;
    }

    public int rang() {
        return rang;
    }

    public int ordre() {
        return ordre;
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

    @Override
    public boolean equals(Object autre) {
        return autre instanceof SubstitutJpa ligne && rang == ligne.rang && ordre == ligne.ordre && Objects.equals(denreeId, ligne.denreeId)
                && quantite.compareTo(ligne.quantite) == 0 && Objects.equals(uniteId, ligne.uniteId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rang, ordre, denreeId, quantite.stripTrailingZeros(), uniteId);
    }
}
