package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImporterBudgetComptableCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ReviserBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Importe un budget du système comptable (VF-27, I7, EF-51) : saisi en brouillon s'il n'existe pas pour ce site, cet exercice
 * et le prestataire qui dessert le site au jour ramené dans l'exercice (sur l'exercice entier ; ADR 0173), sinon révisé en brouillon s'il diffère de la révision courante.
 * Une personne l'approuve ensuite dans la finance : le connecteur ne contourne pas le double contrôle. Un budget reçu dans une autre
 * devise que la devise de tenue est refusé et va donc en quarantaine (ADR 0172). Les gestionnaires reçus agissent pour tout le tenant
 * (compte de service).
 *
 * @see SaisirBudgetGestionnaire
 */
public class ImporterBudgetComptableGestionnaire {

    private final Lectures lectures;
    private final Actions actions;
    private final Horloge horloge;

    /** Budgets lus et chargés, prestataires affectés. */
    public record Lectures(BudgetsLecture budgets, BudgetRepository registre, PrestatairesFinance prestataires) {
    }

    /** Saisie et révision des budgets, pour tout le tenant. */
    public record Actions(SaisirBudgetGestionnaire saisir, ReviserBudgetGestionnaire reviser) {
    }

    public ImporterBudgetComptableGestionnaire(Lectures lectures, Actions actions, Horloge horloge) {
        this.lectures = lectures;
        this.actions = actions;
        this.horloge = horloge;
    }

    /** @return vrai si le budget a été saisi ou révisé, faux s'il était déjà à jour */
    public boolean traiter(ImporterBudgetComptableCommande commande) {
        Exercice exercice = new Exercice(commande.exercice());
        SiteId site = new SiteId(commande.site());
        actions.saisir().devise(commande.locataire(), commande.devise());
        UUID prestataire = prestataire(commande, exercice);
        Optional<BudgetVue> existant = lectures.budgets().budgets(commande.locataire(), CriteresBudgets.pourControleInterne(Optional.of(exercice),
                        Optional.of(site), Optional.empty(), Optional.empty()), new Pagination(1, Pagination.TAILLE_MAXIMALE)).elements().stream()
                .filter(budget -> budget.lieu().prestataireId().equals(prestataire)).findFirst();
        if (existant.isPresent()) {
            return reviser(commande, existant.get().id());
        }
        actions.saisir().traiter(new SaisirBudgetCommande(commande.locataire(), new SaisirBudgetCommande.Saisie(Optional.of(site.valeur()),
                Optional.of(prestataire), Optional.of(exercice.annee()), commande.montants(), commande.devise(),
                SaisirBudgetCommande.Periode.AFFECTATION), commande.auteur()));
        return true;
    }

    private boolean reviser(ImporterBudgetComptableCommande commande, UUID id) {
        Budget budget = lectures.registre().charger(commande.locataire(), new BudgetId(id)).orElseThrow(BudgetIntrouvable::new);
        if (memesMontants(budget.courante().montants(), RepartitionBudget.lire(commande.montants()))) {
            return false;
        }
        actions.reviser().traiter(new ReviserBudgetCommande(commande.locataire(), id, budget.revision().version(), commande.montants(),
                commande.auteur()));
        return true;
    }

    private UUID prestataire(ImporterBudgetComptableCommande commande, Exercice exercice) {
        return lectures.prestataires().prestataires(commande.locataire(), exercice.borner(horloge.aujourdhui())).stream()
                .filter(affecte -> affecte.siteId().equals(commande.site())).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("prestataireId", SaisirBudgetGestionnaire.PRESTATAIRE_NON_AFFECTE))
                .prestataireId();
    }

    /** Montants égaux mois par mois, quelle que soit leur échelle (2500 = 2500.00). */
    static boolean memesMontants(RepartitionBudget courante, RepartitionBudget recue) {
        List<BigDecimal> mois = courante.mois();
        for (int rang = 0; rang < mois.size(); rang++) {
            if (mois.get(rang).compareTo(recue.mois().get(rang)) != 0) {
                return false;
            }
        }
        return true;
    }
}
