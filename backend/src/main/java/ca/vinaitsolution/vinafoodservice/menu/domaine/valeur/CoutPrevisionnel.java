package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;

/**
 * Coût prévisionnel par convive d'un cycle (EF-11, ADR 0121) : chaque repas composé, chaque jour (somme de ses repas) et le cycle
 * (somme de ses jours) ; les mets sans coût ou partiels sont nommés.
 */
public record CoutPrevisionnel(SortedMap<RepasDuCycle, MontantPrevu> repas, SortedMap<Integer, MontantPrevu> jours, MontantPrevu cycle,
                               Set<RecetteId> metsIncomplets) {

    public CoutPrevisionnel {
        repas = java.util.Collections.unmodifiableSortedMap(new java.util.TreeMap<>(repas));
        jours = java.util.Collections.unmodifiableSortedMap(new java.util.TreeMap<>(jours));
        Objects.requireNonNull(cycle, "cycle");
        metsIncomplets = Set.copyOf(metsIncomplets);
    }

    /** Coût moyen par jour du cycle : le coût du cycle réparti sur sa durée. */
    public MontantPrevu moyenneParJour(DureeCycle duree) {
        return new MontantPrevu(cycle.exact().divide(BigDecimal.valueOf(duree.jours()), MathContext.DECIMAL128), cycle.estPartiel());
    }

    /** Repas composés d'un jour, dans l'ordre des types de repas. */
    public List<RepasDuCycle> repasDuJour(int jour) {
        return repas.keySet().stream().filter(repasDuCycle -> repasDuCycle.jour() == jour).toList();
    }
}
