package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Coût de revient d'une recette (EF-08) pour ses portions de base : la somme exacte des lignes chiffrées, arrondie au cent une seule
 * fois. Partiel si une ligne n'est pas chiffrée : la somme est alors un minimum, jamais classé (ADR 0116).
 */
public record CoutRecette(int portionsBase, List<CoutLigne> lignes) {

    public CoutRecette {
        if (portionsBase < 1) {
            throw new IllegalArgumentException("Portions de base non positives");
        }
        lignes = List.copyOf(lignes);
    }

    public boolean estPartiel() {
        return lignes.stream().anyMatch(ligne -> ligne.cause().isPresent());
    }

    public BigDecimal cout() {
        return somme().setScale(CoutLigne.CENTS, RoundingMode.HALF_UP);
    }

    public BigDecimal coutParPortion() {
        return somme().divide(BigDecimal.valueOf(portionsBase), MathContext.DECIMAL128).setScale(CoutLigne.CENTS, RoundingMode.HALF_UP);
    }

    /**
     * Coût du lot mis à l'échelle (VF-88, EF-05, EF-08) : la somme exacte des lignes × portions à produire ÷ portions de base, arrondie
     * au cent une seule fois, comme les quantités mises à l'échelle (ADR 0113). Partiel, c'est un minimum.
     *
     * @throws IllegalArgumentException si les portions ne sont pas positives
     */
    public BigDecimal coutPour(int portions) {
        if (portions < 1) {
            throw new IllegalArgumentException("Portions à produire non positives");
        }
        return somme().multiply(BigDecimal.valueOf(portions)).divide(BigDecimal.valueOf(portionsBase), MathContext.DECIMAL128)
                .setScale(CoutLigne.CENTS, RoundingMode.HALF_UP);
    }

    /** Intervalle du coût par portion selon les bornes du type de plat ; aucun pour un coût partiel ou un type sans bornes. */
    public Optional<IntervalleCout> intervalle(Optional<Bornes> bornes) {
        return estPartiel() ? Optional.empty() : bornes.map(definies -> definies.classer(coutParPortion()));
    }

    private BigDecimal somme() {
        return lignes.stream().map(CoutLigne::coutExact).flatMap(Optional::stream).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
