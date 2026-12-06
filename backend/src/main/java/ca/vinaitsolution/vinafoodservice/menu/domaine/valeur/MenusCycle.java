package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Menus d'un cycle, tels que les règles de composition et le coût prévisionnel les lisent : durée, jours d'exception et choix de
 * chaque repas composé (ordonnés par jour puis par type de repas).
 */
public record MenusCycle(DureeCycle duree, Set<Integer> joursException, SortedMap<RepasDuCycle, List<RecetteId>> repas) {

    public MenusCycle {
        Objects.requireNonNull(duree, "duree");
        joursException = Set.copyOf(joursException);
        repas = Collections.unmodifiableSortedMap(new TreeMap<>(repas.entrySet().stream().filter(entree -> !entree.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> List.copyOf(entree.getValue())))));
    }

    /** Choix d'un repas ; aucun s'il n'est pas composé. */
    public List<RecetteId> choix(RepasDuCycle repasDuCycle) {
        return repas.getOrDefault(repasDuCycle, List.of());
    }

    /** Mets servis au moins une fois dans le cycle. */
    public Set<RecetteId> mets() {
        return repas.values().stream().flatMap(List::stream).collect(Collectors.toUnmodifiableSet());
    }

    public boolean estException(int jour) {
        return joursException.contains(jour);
    }

    /**
     * Écart en jours entre deux jours du cycle, le cycle recommençant après son dernier jour : le plus court des deux sens
     * (jours 1 et 14 d'un cycle de 14 jours : 1 jour).
     */
    public int ecart(int premier, int second) {
        int direct = Math.abs(second - premier);
        return Math.min(direct, duree.jours() - direct);
    }
}
