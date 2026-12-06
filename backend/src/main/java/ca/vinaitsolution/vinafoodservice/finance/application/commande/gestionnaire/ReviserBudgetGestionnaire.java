package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReviserBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;


/**
 * Révise un budget (VF-22 ; ADR 0159) : une nouvelle révision en brouillon, sur la version lue ; la révision approuvée continue de
 * mesurer la consommation jusqu'à l'approbation de la nouvelle.
 */
public class ReviserBudgetGestionnaire {

    private final AccesBudgets acces;
    private final Horloge horloge;

    public ReviserBudgetGestionnaire(AccesBudgets acces, Horloge horloge) {
        this.acces = acces;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(ReviserBudgetCommande commande) {
        Budget budget = acces.exiger(commande.locataire(), commande.budget(), PermissionBudget.SAISIR);
        budget.reviser(RepartitionBudget.lire(commande.montants()),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.budgets().enregistrer(budget, commande.versionLue());
        return new VersionEnregistreeVue(budget.revision().version().numero());
    }
}
