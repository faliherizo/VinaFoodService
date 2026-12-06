package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Écart hors norme (EF-63, ADR 0155) : invariant du domaine, commun à tous les tenants — seuls le seuil et la fenêtre sont des
 * données du tenant. La norme d'une valeur est la médiane de son historique, sa dispersion l'écart absolu médian (MAD, au moins une
 * unité : un historique constant ne rend pas toute variation infinie) ; le score robuste est 0,6745 × (valeur − médiane) / MAD.
 * Une valeur est hors norme si son score atteint le seuil en valeur absolue, critique s'il atteint deux fois le seuil. Il faut au
 * moins {@value #OBSERVATIONS_MIN} observations.
 */
public final class PolitiqueEcartRobuste {

    public static final int OBSERVATIONS_MIN = 7;
    static final BigDecimal FACTEUR = new BigDecimal("0.6745");
    private static final int ECHELLE = 4;

    private PolitiqueEcartRobuste() {
    }

    /** Norme de l'historique : médiane, dispersion, bornes de l'intervalle admis au seuil, nombre d'observations. */
    public record Norme(BigDecimal mediane, BigDecimal dispersion, BigDecimal borneBasse, BigDecimal borneHaute, int observations) {

        public Norme {
            Objects.requireNonNull(mediane, "mediane");
            Objects.requireNonNull(dispersion, "dispersion");
            Objects.requireNonNull(borneBasse, "borneBasse");
            Objects.requireNonNull(borneHaute, "borneHaute");
        }
    }

    /** Valeur hors norme, sa norme et son score robuste (deux décimales). */
    public record Ecart(BigDecimal valeur, Norme norme, BigDecimal score) {

        public Ecart {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(norme, "norme");
            Objects.requireNonNull(score, "score");
        }
    }

    /** Écart de la valeur à la norme de l'historique ; vide sous le seuil ou faute d'observations suffisantes. */
    public static Optional<Ecart> evaluer(List<BigDecimal> historique, BigDecimal valeur, BigDecimal seuil) {
        if (historique.size() < OBSERVATIONS_MIN) {
            return Optional.empty();
        }
        BigDecimal mediane = mediane(historique);
        BigDecimal dispersion = mediane(historique.stream().map(observation -> observation.subtract(mediane).abs()).toList())
                .max(BigDecimal.ONE);
        BigDecimal score = FACTEUR.multiply(valeur.subtract(mediane)).divide(dispersion, 2, RoundingMode.HALF_UP);
        if (score.abs().compareTo(seuil) < 0) {
            return Optional.empty();
        }
        BigDecimal marge = seuil.multiply(dispersion).divide(FACTEUR, 1, RoundingMode.HALF_UP);
        return Optional.of(new Ecart(valeur, new Norme(mediane.stripTrailingZeros(), dispersion.stripTrailingZeros(),
                mediane.subtract(marge).max(BigDecimal.ZERO).stripTrailingZeros(), mediane.add(marge).stripTrailingZeros(),
                historique.size()), score));
    }

    public static GraviteAlerte gravite(Ecart ecart, BigDecimal seuil) {
        return ecart.score().abs().compareTo(seuil.add(seuil)) >= 0 ? GraviteAlerte.CRITIQUE : GraviteAlerte.AVERTISSEMENT;
    }

    static BigDecimal mediane(List<BigDecimal> valeurs) {
        List<BigDecimal> triees = valeurs.stream().sorted().toList();
        int milieu = triees.size() / 2;
        if (triees.size() % 2 == 1) {
            return triees.get(milieu);
        }
        return triees.get(milieu - 1).add(triees.get(milieu)).divide(BigDecimal.TWO, ECHELLE, RoundingMode.HALF_UP);
    }
}
