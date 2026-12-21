package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Gravité des saisies incohérentes et des modifications tardives (EF-63) : invariants du domaine. Une saisie incohérente fausse à
 * coup sûr ce qui la lit : critique. Une saisie tardive avertit à trois fois le délai admis, informe en deçà.
 *
 * <p>VF-39 (ADR 0167) : un bilan contradictoire (servi supérieur au produit, perte supérieure au stock) est critique comme une
 * incohérence ; un dépassement de la commande ou du prix convenu avertit, et devient critique à trois fois la tolérance (au-delà de
 * 30 % pour une tolérance nulle) ; une modification après clôture avertit toujours — elle change une période déjà arrêtée.
 */
public final class PolitiqueGraviteAnomalies {

    private PolitiqueGraviteAnomalies() {
    }

    public static GraviteAlerte incoherence() {
        return GraviteAlerte.CRITIQUE;
    }

    public static GraviteAlerte tardive(long delaiJours, int seuil) {
        return delaiJours >= 3L * seuil ? GraviteAlerte.AVERTISSEMENT : GraviteAlerte.INFORMATION;
    }

    /** Écart (en %) qui rend critique un dépassement admis sans tolérance. */
    static final int ECART_CRITIQUE_SANS_TOLERANCE = 30;

    public static GraviteAlerte depassement(BigDecimal ecartPourcentage, int tolerance) {
        int critique = tolerance == 0 ? ECART_CRITIQUE_SANS_TOLERANCE : 3 * tolerance;
        return ecartPourcentage.compareTo(BigDecimal.valueOf(critique)) >= 0 ? GraviteAlerte.CRITIQUE : GraviteAlerte.AVERTISSEMENT;
    }

    /**
     * Prix facturé hors du prix convenu (VF-60) : comme un dépassement, à la tolérance appliquée arrondie à l'entier supérieur — un
     * écart qui atteint trois fois la tolérance (30 % sans tolérance) est critique.
     */
    public static GraviteAlerte prixFacture(BigDecimal ecartPourcentage, BigDecimal toleranceAppliquee) {
        return depassement(ecartPourcentage, toleranceAppliquee.setScale(0, RoundingMode.CEILING).intValueExact());
    }

    public static GraviteAlerte apresCloture() {
        return GraviteAlerte.AVERTISSEMENT;
    }
}
