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
 * Menus d'un cycle, tels que les règles de composition et le coût prévisionnel les lisent : durée, jours d'exception, choix de
 * chaque repas composé (ordonnés par jour puis par type de repas) et variantes servies de ses mets (VF-89 ; seules celles des mets
 * encore servis sont gardées).
 */
public record MenusCycle(DureeCycle duree, Set<Integer> joursException, SortedMap<RepasDuCycle, List<RecetteId>> repas,
                         Map<RepasDuCycle, VariantesRepas> variantes) {

    public MenusCycle {
        Objects.requireNonNull(duree, "duree");
        joursException = Set.copyOf(joursException);
        repas = Collections.unmodifiableSortedMap(new TreeMap<>(repas.entrySet().stream().filter(entree -> !entree.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> List.copyOf(entree.getValue())))));
        SortedMap<RepasDuCycle, List<RecetteId>> composes = repas;
        variantes = variantes.entrySet().stream().filter(entree -> composes.containsKey(entree.getKey()))
                .map(entree -> Map.entry(entree.getKey(), entree.getValue().restreintes(composes.get(entree.getKey()))))
                .filter(entree -> !entree.getValue().estVide()).collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /** Menus dont chaque mets est servi selon sa composition prévue. */
    public MenusCycle(DureeCycle duree, Set<Integer> joursException, SortedMap<RepasDuCycle, List<RecetteId>> repas) {
        this(duree, joursException, repas, Map.of());
    }

    /** Variantes servies d'un repas ; aucune s'il n'en a pas. */
    public VariantesRepas variantes(RepasDuCycle repasDuCycle) {
        return variantes.getOrDefault(repasDuCycle, VariantesRepas.AUCUNE);
    }

    /** Mets d'un repas tels qu'ils sont servis, dans l'ordre. */
    public List<MetsServi> servis(RepasDuCycle repasDuCycle) {
        VariantesRepas duRepas = variantes(repasDuCycle);
        return choix(repasDuCycle).stream().map(mets -> new MetsServi(mets, duRepas.de(mets))).toList();
    }

    /** Mets servis au moins une fois dans le cycle, chacun sous chaque forme servie (prévue ou variante). */
    public Set<MetsServi> metsServis() {
        return repas.keySet().stream().flatMap(repasDuCycle -> servis(repasDuCycle).stream()).collect(Collectors.toUnmodifiableSet());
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
