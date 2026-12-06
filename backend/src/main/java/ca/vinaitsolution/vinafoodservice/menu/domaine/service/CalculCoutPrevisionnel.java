package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Coût prévisionnel par convive d'un cycle (EF-11, ADR 0121) : chaque repas par la politique du coût par convive, chaque jour par la
 * somme de ses repas, le cycle par la somme de ses jours. Un mets absent de {@code couts} n'a pas de coût (plus de version active).
 */
public final class CalculCoutPrevisionnel {

    private final PolitiqueCoutConvive politique;

    public CalculCoutPrevisionnel(PolitiqueCoutConvive politique) {
        this.politique = Objects.requireNonNull(politique, "politique");
    }

    /** Code de la politique publiée avec le coût (ADR 0104). */
    public String regle() {
        return politique.code();
    }

    public CoutPrevisionnel calculer(MenusCycle menus, Map<RecetteId, CoutMets> couts) {
        SortedMap<RepasDuCycle, MontantPrevu> repas = new TreeMap<>();
        menus.repas().forEach((repasDuCycle, choix) -> repas.put(repasDuCycle,
                politique.coutParConvive(choix.stream().map(recette -> Optional.ofNullable(couts.get(recette))).toList())));
        SortedMap<Integer, MontantPrevu> jours = new TreeMap<>();
        repas.forEach((repasDuCycle, montant) -> jours.merge(repasDuCycle.jour(), montant, MontantPrevu::plus));
        MontantPrevu cycle = jours.values().stream().reduce(MontantPrevu.NUL, MontantPrevu::plus);
        Set<RecetteId> incomplets = menus.mets().stream()
                .filter(recette -> Optional.ofNullable(couts.get(recette)).map(CoutMets::estPartiel).orElse(true))
                .collect(Collectors.toSet());
        return new CoutPrevisionnel(repas, jours, cycle, incomplets);
    }
}
