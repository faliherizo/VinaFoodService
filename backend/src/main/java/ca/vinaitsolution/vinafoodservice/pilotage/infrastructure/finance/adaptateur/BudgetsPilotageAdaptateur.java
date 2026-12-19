package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.finance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ConsommationBudgetsPubliee;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationBudgetPublieeVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Consommation des budgets publiée par la finance, demandée par lots de {@value ConsommationBudgetsPubliee#SITES_MAX} sites. */
@Component
public class BudgetsPilotageAdaptateur implements BudgetsPilotage {

    private final ConsommationBudgetsPubliee budgets;

    public BudgetsPilotageAdaptateur(ConsommationBudgetsPubliee budgets) {
        this.budgets = budgets;
    }

    @Override
    public List<BudgetSitePilotageVue> consommations(LocataireId locataire, Set<UUID> sites, LocalDate jour) {
        List<UUID> tries = sites.stream().sorted().toList();
        List<BudgetSitePilotageVue> vues = new ArrayList<>();
        for (int debut = 0; debut < tries.size(); debut += ConsommationBudgetsPubliee.SITES_MAX) {
            Set<UUID> lot = Set.copyOf(tries.subList(debut, Math.min(debut + ConsommationBudgetsPubliee.SITES_MAX, tries.size())));
            budgets.consommations(locataire, lot, jour).forEach(vue -> vues.add(vue(vue)));
        }
        return vues;
    }

    static BudgetSitePilotageVue vue(ConsommationBudgetPublieeVue vue) {
        ConsommationBudgetPublieeVue.Montants montants = vue.montants();
        return new BudgetSitePilotageVue(vue.siteId(), vue.budgetId(), vue.exercice(), new BudgetSitePilotageVue.Montants(
                montants.budgetAnnuel(), montants.budgetAuJour(), montants.realise(), montants.engage(), montants.disponible()), vue.ecart());
    }
}
