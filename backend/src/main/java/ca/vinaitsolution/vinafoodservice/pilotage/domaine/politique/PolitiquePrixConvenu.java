package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Prix facturé contre prix convenu (EF-63, VF-60, ADR 0187) : invariants du domaine. Une ligne de facture sort du prix convenu quand
 * l'écart de son prix unitaire, en hausse ou en baisse, dépasse la tolérance en pourcentage <em>et</em> que l'écart de la ligne (quantité
 * facturée × écart unitaire) dépasse la tolérance en montant : un écart minime en valeur, ou proportionnellement faible, n'est pas une
 * anomalie. La tolérance en pourcentage appliquée est la plus large de celle du tenant et de celle négociée au contrat : un prix que le
 * contrat admet n'est jamais signalé. Un prix convenu nul ou négatif ne permet aucune comparaison.
 */
public final class PolitiquePrixConvenu {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);
    private static final int DECIMALES_POURCENTAGE = 1;
    private static final int DECIMALES_MONTANT = 2;

    private PolitiquePrixConvenu() {
    }

    /** Tolérances appliquées : en pourcentage du prix convenu, et en montant de la ligne. */
    public record Tolerance(BigDecimal pourcentage, BigDecimal montant) {

        public Tolerance {
            Objects.requireNonNull(pourcentage, "pourcentage");
            Objects.requireNonNull(montant, "montant");
        }
    }

    /** Écart constaté : en pourcentage du prix convenu (absolu, au dixième) et sur la ligne (signé, au cent : positif si facturé au-dessus). */
    public record Ecart(BigDecimal pourcentage, BigDecimal montant) {

        public Ecart {
            Objects.requireNonNull(pourcentage, "pourcentage");
            Objects.requireNonNull(montant, "montant");
        }
    }

    /** La plus large de la tolérance du tenant et de celle du contrat, en pourcentage. */
    public static BigDecimal toleranceAppliquee(int toleranceTenant, BigDecimal toleranceAccord) {
        return BigDecimal.valueOf(toleranceTenant).max(toleranceAccord);
    }

    /** L'écart de la ligne s'il sort des deux tolérances ; vide sinon. */
    public static Optional<Ecart> horsConvenu(BigDecimal convenu, BigDecimal facture, BigDecimal quantite, Tolerance tolerance) {
        if (convenu.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal difference = facture.subtract(convenu);
        BigDecimal pourcentage = difference.abs().multiply(CENT).divide(convenu, DECIMALES_POURCENTAGE, RoundingMode.HALF_UP);
        BigDecimal montant = difference.multiply(quantite).setScale(DECIMALES_MONTANT, RoundingMode.HALF_UP);
        boolean estHors = pourcentage.compareTo(tolerance.pourcentage()) > 0 && montant.abs().compareTo(tolerance.montant()) > 0;
        return estHors ? Optional.of(new Ecart(pourcentage, montant)) : Optional.empty();
    }
}
