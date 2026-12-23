package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireBudgetRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Optional;

/** Détail d'un budget du tenant dont le site est dans la portée de {@code finance.budget.lire} ; sinon il n'existe pas pour l'appelant. */
public class LireBudgetGestionnaire {

    private final BudgetsLecture lecture;
    private final SitesBudgets sites;
    private final PorteeBudgets portee;

    public LireBudgetGestionnaire(BudgetsLecture lecture, SitesBudgets sites, PorteeBudgets portee) {
        this.lecture = lecture;
        this.sites = sites;
        this.portee = portee;
    }

    public Optional<BudgetDetailVue> traiter(LireBudgetRequete requete) {
        portee.sites(PermissionBudget.LIRE);
        return lecture.budget(requete.locataire(), new BudgetId(requete.budget()))
                .filter(detail -> portee.couvre(PermissionBudget.LIRE, new SiteId(detail.budget().lieu().siteId()))
                        && portee.voit(detail.budget().lieu().prestataireId()))
                .map(detail -> detail.avecSiteNom(sites.noms(requete.locataire()).getOrDefault(detail.budget().lieu().siteId(), "")));
    }
}
