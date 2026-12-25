package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasAChiffrer;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Coût prévisionnel par convive d'un cycle (EF-11, ADR 0121, 0204) : chaque repas par la politique du coût par convive, sur ses mets
 * <strong>tels qu'ils sont servis</strong> (composition prévue ou variante, VF-89), chaque jour par la somme de ses repas, le cycle
 * par la somme de ses jours. Un mets servi absent des coûts n'a pas de coût (plus de version active, variante non prévue).
 */
public final class CalculCoutPrevisionnel {

    private final PolitiqueCoutConvive politique;

    public CalculCoutPrevisionnel(PolitiqueCoutConvive politique) {
        this.politique = Objects.requireNonNull(politique, "politique");
    }

    /** Ce que le calcul lit : le coût de chaque mets servi, le type de plat des mets et, par repas estimé, ses parts prévues par type. */
    public record Donnees(Map<MetsServi, CoutMets> couts, Map<RecetteId, TypePlatId> types,
                          Map<RepasDuCycle, Map<TypePlatId, BigDecimal>> partsPrevues) {

        public Donnees {
            couts = Map.copyOf(couts);
            types = Map.copyOf(types);
            partsPrevues = Map.copyOf(partsPrevues);
        }

        /** Coûts seuls, sans type ni popularité (parts égales). */
        public static Donnees couts(Map<MetsServi, CoutMets> couts) {
            return new Donnees(couts, Map.of(), Map.of());
        }
    }

    /** Code de la politique publiée avec le coût (ADR 0104). */
    public String regle() {
        return politique.code();
    }

    public CoutPrevisionnel calculer(MenusCycle menus, Donnees donnees) {
        SortedMap<RepasDuCycle, CoutConvive> repas = new TreeMap<>();
        menus.repas().keySet().forEach(repasDuCycle -> repas.put(repasDuCycle, politique.coutParConvive(new RepasAChiffrer(
                menus.servis(repasDuCycle).stream().map(servi -> new RepasAChiffrer.Choix(servi.recette(),
                        Optional.ofNullable(donnees.types().get(servi.recette())), Optional.ofNullable(donnees.couts().get(servi)))).toList(),
                Optional.ofNullable(donnees.partsPrevues().get(repasDuCycle))))));
        SortedMap<Integer, MontantPrevu> jours = new TreeMap<>();
        repas.forEach((repasDuCycle, cout) -> jours.merge(repasDuCycle.jour(), cout.montant(), MontantPrevu::plus));
        MontantPrevu cycle = jours.values().stream().reduce(MontantPrevu.NUL, MontantPrevu::plus);
        Set<RecetteId> incomplets = menus.metsServis().stream()
                .filter(servi -> Optional.ofNullable(donnees.couts().get(servi)).map(CoutMets::estPartiel).orElse(true))
                .map(MetsServi::recette).collect(Collectors.toSet());
        return new CoutPrevisionnel(repas, jours, cycle, incomplets);
    }
}
