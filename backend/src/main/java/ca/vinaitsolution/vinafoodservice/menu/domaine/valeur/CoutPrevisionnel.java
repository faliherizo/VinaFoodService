package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Coût prévisionnel par convive d'un cycle (EF-11, ADR 0121, 0204) : chaque repas composé (montant, parts de ses choix et leur
 * origine), chaque jour (somme de ses repas) et le cycle (somme de ses jours) ; les mets sans coût ou partiels sont nommés.
 */
public record CoutPrevisionnel(SortedMap<RepasDuCycle, CoutConvive> repas, SortedMap<Integer, MontantPrevu> jours, MontantPrevu cycle,
                               Set<RecetteId> metsIncomplets) {

    public CoutPrevisionnel {
        repas = Collections.unmodifiableSortedMap(new TreeMap<>(repas));
        jours = Collections.unmodifiableSortedMap(new TreeMap<>(jours));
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

    /** Nombre de repas dont les parts viennent de cette origine (facteur publié, ADR 0104). */
    public long repasPonderes(Ponderation ponderation) {
        return repas.values().stream().filter(cout -> cout.ponderation() == ponderation).count();
    }
}
