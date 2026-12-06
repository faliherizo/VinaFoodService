package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Map;
import java.util.Optional;

/** Popularité prévue des repas d'un cycle (VF-17) ; un repas absent n'a pas été estimé (aucun mets typé, ou rien demandé). */
public record PopularitesCycle(Map<RepasDuCycle, PopulariteRepas> repas) {

    public static final PopularitesCycle AUCUNE = new PopularitesCycle(Map.of());

    public PopularitesCycle {
        repas = Map.copyOf(repas);
    }

    public Optional<PopulariteRepas> de(RepasDuCycle repasDuCycle) {
        return Optional.ofNullable(repas.get(repasDuCycle));
    }
}
