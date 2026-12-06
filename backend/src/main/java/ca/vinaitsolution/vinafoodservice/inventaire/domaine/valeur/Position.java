package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Position d'une denrée à un site, déduite du journal (EF-33) : quantité théorique (somme des quantités), valeur (somme des valeurs)
 * et dernier coût d'une entrée. Le coût moyen pondéré est valeur ÷ quantité tant que la quantité est positive (ADR 0124).
 */
public record Position(BigDecimal quantite, BigDecimal valeur, Optional<BigDecimal> dernierCoutEntrant) {

    public static final int DECIMALES_COUT = 6;
    public static final Position VIDE = new Position(BigDecimal.ZERO, BigDecimal.ZERO, Optional.empty());

    public Position {
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(dernierCoutEntrant, "dernierCoutEntrant");
    }

    /**
     * Coût moyen pondéré : valeur ÷ quantité (jamais négatif) si la quantité est positive ; sinon le dernier coût d'entrée ; sinon 0
     * (aucune entrée valorisée n'est encore connue).
     */
    public BigDecimal coutMoyen() {
        if (quantite.signum() > 0) {
            return valeur.max(BigDecimal.ZERO).divide(quantite, DECIMALES_COUT, RoundingMode.HALF_UP);
        }
        return dernierCoutEntrant.orElse(BigDecimal.ZERO);
    }
}
