package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerBudgetsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Liste paginée des budgets des sites de la portée de {@code finance.budget.lire} (VF-22), nommés par l'organisation. */
public class ListerBudgetsGestionnaire {

    private final BudgetsLecture lecture;
    private final SitesBudgets sites;
    private final PorteeBudgets portee;

    public ListerBudgetsGestionnaire(BudgetsLecture lecture, SitesBudgets sites, PorteeBudgets portee) {
        this.lecture = lecture;
        this.sites = sites;
        this.portee = portee;
    }

    public Page<BudgetVue> traiter(ListerBudgetsRequete requete) {
        ListerBudgetsRequete.Filtre filtre = requete.filtre();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Exercice> exercice = filtre.exercice().flatMap(annee -> erreurs.champ(() -> new Exercice(annee)));
        Optional<EtatBudget> etat = erreurs.champ(() -> CriteresBudgets.etat(filtre.etat())).flatMap(trouve -> trouve);
        erreurs.verifier();
        CriteresBudgets criteres = new CriteresBudgets(exercice, filtre.site().map(SiteId::new), etat, portee.sites(PermissionBudget.LIRE),
                portee.prestataire());
        Map<UUID, String> noms = sites.noms(requete.locataire());
        return lecture.budgets(requete.locataire(), criteres, requete.pagination())
                .convertir(budget -> budget.avecSiteNom(noms.getOrDefault(budget.lieu().siteId(), "")));
    }
}
