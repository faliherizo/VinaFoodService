package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ApprouverBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;

/**
 * Approuve la révision courante d'un budget (VF-22 ; ADR 0159) sur la version lue, par une autre personne que son auteur (séparation
 * des tâches) ; elle mesure dès lors la consommation.
 */
public class ApprouverBudgetGestionnaire {

    private final AccesBudgets acces;
    private final Horloge horloge;

    public ApprouverBudgetGestionnaire(AccesBudgets acces, Horloge horloge) {
        this.acces = acces;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(ApprouverBudgetCommande commande) {
        Budget budget = acces.exiger(commande.locataire(), commande.budget(), PermissionBudget.APPROUVER);
        budget.approuver(new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.budgets().enregistrer(budget, commande.versionLue());
        return new VersionEnregistreeVue(budget.revision().version().numero());
    }
}
