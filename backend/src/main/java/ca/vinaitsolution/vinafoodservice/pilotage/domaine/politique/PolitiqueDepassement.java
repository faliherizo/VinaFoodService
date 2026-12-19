package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Dépassement d'une quantité de référence par une quantité constatée, à une tolérance près exprimée en pourcentage (EF-63, VF-39,
 * ADR 0167) : servi contre produit, perte contre stock, livré contre commandé, prix reçu contre prix convenu. Une référence nulle
 * (ou négative : stock déjà épuisé) est dépassée par toute quantité positive ; l'écart publié vaut alors 100 %.
 */
public final class PolitiqueDepassement {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);
    private static final int DECIMALES = 1;

    private PolitiqueDepassement() {
    }

    /** Écart en pourcentage de la référence si la quantité constatée la dépasse au-delà de la tolérance ; vide sinon. */
    public static Optional<BigDecimal> ecart(BigDecimal reference, BigDecimal constatee, int tolerancePourcentage) {
        if (constatee.signum() <= 0 || constatee.compareTo(reference) <= 0) {
            return Optional.empty();
        }
        if (reference.signum() <= 0) {
            return Optional.of(CENT.setScale(DECIMALES, RoundingMode.HALF_UP));
        }
        BigDecimal ecart = constatee.subtract(reference).multiply(CENT).divide(reference, DECIMALES, RoundingMode.HALF_UP);
        return ecart.compareTo(BigDecimal.valueOf(tolerancePourcentage)) > 0 ? Optional.of(ecart) : Optional.empty();
    }

    /** Écart absolu en pourcentage entre un prix constaté et le prix convenu, s'il sort de l'intervalle ± tolérance ; vide sinon. */
    public static Optional<BigDecimal> ecartAbsolu(BigDecimal convenu, BigDecimal constate, int tolerancePourcentage) {
        if (convenu.signum() <= 0) {
            return Optional.empty();
        }
        BigDecimal ecart = constate.subtract(convenu).abs().multiply(CENT).divide(convenu, DECIMALES, RoundingMode.HALF_UP);
        return ecart.compareTo(BigDecimal.valueOf(tolerancePourcentage)) > 0 ? Optional.of(ecart) : Optional.empty();
    }
}
