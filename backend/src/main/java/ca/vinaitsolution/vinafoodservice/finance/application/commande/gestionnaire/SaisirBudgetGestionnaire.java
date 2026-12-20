package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Saisit le budget d'un site pour un exercice (VF-22, EF-51 ; ADR 0159) : révision 1 en brouillon. Le site doit être dans la portée de
 * {@code finance.budget.saisir} ; le prestataire, celui qui dessert le site au jour ramené dans l'exercice (le 1er janvier d'un
 * exercice futur, le 31 décembre d'un exercice passé). Toutes les erreurs de forme sont rendues ensemble ; un site n'a qu'un budget
 * par exercice. Un budget est tenu dans la devise de tenue du tenant, retenue sans devise saisie (ADR 0172).
 */
public class SaisirBudgetGestionnaire {

    public static final String SITE_REQUIS = "finance.budget.site-requis";
    public static final String PRESTATAIRE_NON_AFFECTE = "finance.budget.prestataire-non-affecte";
    public static final String DEVISE_NON_TENUE = "finance.budget.devise-non-tenue";

    private final BudgetRepository budgets;
    private final Sources sources;
    private final Services services;

    /** Sites et prestataires de l'organisation. */
    public record Sources(SitesFinance sites, PrestatairesFinance prestataires) {
    }

    /** Portée, horloge, identifiants et devise de tenue du tenant. */
    public record Services(PorteeBudgets portee, Horloge horloge, GenerateurIdentifiant identifiants, DeviseTenue tenue) {
    }

    public SaisirBudgetGestionnaire(BudgetRepository budgets, Sources sources, Services services) {
        this.budgets = budgets;
        this.sources = sources;
        this.services = services;
    }

    /** Valeurs de forme valide d'une saisie. */
    private record Valeurs(SiteId site, Exercice exercice, RepartitionBudget montants, Devise devise) {
    }

    public BudgetCreeVue traiter(SaisirBudgetCommande commande) {
        services.portee().sites(PermissionBudget.SAISIR);
        Valeurs valeurs = valeurs(commande);
        if (!services.portee().couvre(PermissionBudget.SAISIR, valeurs.site())
                || sources.sites().site(commande.locataire(), valeurs.site()).isEmpty()) {
            throw new SiteIntrouvable();
        }
        PrestataireSiteFinanceVue prestataire = prestataire(commande, valeurs);
        Budget.Affectation affectation = new Budget.Affectation(valeurs.site(), new Budget.Prestataire(
                new PrestataireId(prestataire.prestataireId()), prestataire.nom()), valeurs.exercice(), valeurs.devise());
        Budget budget = Budget.saisir(new Budget.Identite(new BudgetId(services.identifiants().nouveau()), commande.locataire()),
                affectation, valeurs.montants(), new Acte(commande.auteur(), services.horloge().maintenant()));
        budgets.ajouter(budget);
        return new BudgetCreeVue(budget.id().valeur(), budget.revision().version().numero());
    }

    private Valeurs valeurs(SaisirBudgetCommande commande) {
        SaisirBudgetCommande.Saisie saisie = commande.saisie();
        ErreursValidation erreurs = new ErreursValidation();
        if (saisie.site().isEmpty()) {
            erreurs.ajouter("siteId", SITE_REQUIS);
        }
        Optional<Exercice> exercice = erreurs.champ(() -> new Exercice(saisie.exercice().orElse(0)));
        Optional<RepartitionBudget> montants = erreurs.champ(() -> RepartitionBudget.lire(saisie.montants()));
        Optional<Devise> devise = erreurs.champ(() -> devise(commande.locataire(), saisie.devise()));
        erreurs.verifier();
        return new Valeurs(new SiteId(saisie.site().orElseThrow()), exercice.orElseThrow(), montants.orElseThrow(), devise.orElseThrow());
    }

    /**
     * Devise d'un budget : la devise de tenue, retenue si aucune n'est saisie.
     *
     * @throws ValidationEchouee sur {@code devise} si le code est mal formé ou n'est pas la devise de tenue
     */
    public Devise devise(LocataireId locataire, Optional<String> saisie) {
        Devise tenue = services.tenue().de(locataire);
        Devise devise = saisie.map(Devise::new).orElse(tenue);
        if (!devise.equals(tenue)) {
            throw ValidationEchouee.surLeChamp("devise", DEVISE_NON_TENUE);
        }
        return devise;
    }

    private PrestataireSiteFinanceVue prestataire(SaisirBudgetCommande commande, Valeurs valeurs) {
        LocalDate jour = valeurs.exercice().borner(services.horloge().aujourdhui());
        return commande.saisie().prestataire().flatMap(demande -> sources.prestataires().prestataires(commande.locataire(), jour).stream()
                        .filter(affecte -> affecte.siteId().equals(valeurs.site().valeur()) && affecte.prestataireId().equals(demande))
                        .findFirst())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("prestataireId", PRESTATAIRE_NON_AFFECTE));
    }
}
