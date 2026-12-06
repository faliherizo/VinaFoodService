package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Comparator;
import java.util.Objects;

/** Un repas du cycle : un jour du cycle (à partir de 1) et un type de repas ; ordonné par jour, puis par type. */
public record RepasDuCycle(int jour, TypeRepasId typeRepas) implements Comparable<RepasDuCycle> {

    private static final Comparator<RepasDuCycle> ORDRE = Comparator.comparingInt(RepasDuCycle::jour)
            .thenComparing(RepasDuCycle::typeRepas);

    public RepasDuCycle {
        Objects.requireNonNull(typeRepas, "typeRepas");
    }

    @Override
    public int compareTo(RepasDuCycle autre) {
        return ORDRE.compare(this, autre);
    }
}
