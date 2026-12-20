package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteJourVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Attribution des écritures d'un site à ses budgets (ADR 0173) : chaque cumul du jour va au budget dont la période de service couvre
 * sa date ; un jour qu'aucune période ne couvre reste « non attribué ». L'attribution se fait à la lecture : changer une période
 * réattribue les écritures sans en réécrire aucune.
 */
public final class AttributionEcritures {

    private AttributionEcritures() {
    }

    /** Cumuls par budget, total du site, part non attribuée et cumuls du jour attribués (pour les séries par période). */
    public record Attribution(Map<UUID, Cumuls> parBudget, Cumuls total, Cumuls nonAttribue, List<CumulJourVue> attribues) {

        public Attribution {
            parBudget = Map.copyOf(parBudget);
            attribues = List.copyOf(attribues);
        }

        public Cumuls du(UUID budget) {
            return parBudget.getOrDefault(budget, Cumuls.AUCUN);
        }

        /** Somme des cumuls attribués à un budget. */
        public Cumuls attribue() {
            return parBudget.values().stream().reduce(Cumuls.AUCUN, Cumuls::plus);
        }
    }

    public static Attribution attribuer(List<BudgetExerciceVue> budgets, List<CumulSiteJourVue> jours) {
        Map<UUID, Cumuls> parBudget = new LinkedHashMap<>();
        List<CumulJourVue> attribues = new ArrayList<>();
        Cumuls total = Cumuls.AUCUN;
        Cumuls nonAttribue = Cumuls.AUCUN;
        for (CumulSiteJourVue jour : jours) {
            Cumuls cumul = Cumuls.AUCUN.plus(jour.nature(), jour.somme());
            total = total.plus(cumul);
            Optional<BudgetExerciceVue> budget = budgets.stream().filter(candidat -> candidat.periode().contient(jour.jour())).findFirst();
            if (budget.isPresent()) {
                parBudget.merge(budget.get().budgetId(), cumul, Cumuls::plus);
                attribues.add(new CumulJourVue(jour.jour(), jour.nature(), jour.somme()));
            } else {
                nonAttribue = nonAttribue.plus(cumul);
            }
        }
        return new Attribution(parBudget, total, nonAttribue, attribues);
    }
}
