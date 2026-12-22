package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirBudgetCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AffectationFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Optional;
import java.util.UUID;

/**
 * Saisit le budget d'un site pour un exercice (VF-22, EF-51 ; ADR 0159, 0173) : révision 1 en brouillon. Le site doit être dans la portée
 * de {@code finance.budget.saisir}. Le budget couvre une période de service dans l'exercice — sans période saisie, celle où le prestataire
 * dessert le site selon l'organisation ; le prestataire doit avoir desservi le site pendant cette période, et la période ne chevauche celle d'aucun autre budget du site pour
 * l'exercice ; un mois hors de la période vaut 0. Toutes les erreurs de forme sont rendues ensemble ; un prestataire n'a qu'un budget
 * par site et exercice. Un budget est tenu dans la devise de tenue du tenant, retenue sans devise saisie (ADR 0172).
 */
public class SaisirBudgetGestionnaire {

    public static final String SITE_REQUIS = "finance.budget.site-requis";
    public static final String PRESTATAIRE_NON_AFFECTE = "finance.budget.prestataire-non-affecte";
    public static final String DEVISE_NON_TENUE = "finance.budget.devise-non-tenue";

    /** Les budgets d'un site pour un exercice : un par prestataire, donc bien moins que la taille maximale d'une page. */
    private static final Pagination DU_SITE = new Pagination(1, Pagination.TAILLE_MAXIMALE);

    private final BudgetRepository budgets;
    private final Sources sources;
    private final Services services;

    /** Sites et prestataires de l'organisation, budgets déjà saisis. */
    public record Sources(SitesFinance sites, PrestatairesFinance prestataires, BudgetsLecture budgets) {
    }

    /** Portée, horloge, identifiants et devise de tenue du tenant. */
    public record Services(PorteeBudgets portee, Horloge horloge, GenerateurIdentifiant identifiants, DeviseTenue tenue) {
    }

    public SaisirBudgetGestionnaire(BudgetRepository budgets, Sources sources, Services services) {
        this.budgets = budgets;
        this.sources = sources;
        this.services = services;
    }

    /** Valeurs de forme valide d'une saisie ; la période n'est saisie que si l'une de ses bornes l'est. */
    private record Valeurs(SiteId site, Exercice exercice, RepartitionBudget montants, Devise devise, Optional<PeriodeService> periode) {

        PeriodeService demandee() {
            return periode.orElse(PeriodeService.exercice(exercice));
        }
    }

    public BudgetCreeVue traiter(SaisirBudgetCommande commande) {
        services.portee().sites(PermissionBudget.SAISIR);
        Valeurs valeurs = valeurs(commande);
        if (!services.portee().couvre(PermissionBudget.SAISIR, valeurs.site())
                || sources.sites().site(commande.locataire(), valeurs.site()).isEmpty()) {
            throw new SiteIntrouvable();
        }
        AffectationFinanceVue prestataire = prestataire(commande, valeurs);
        PeriodeService periode = valeurs.periode().orElse(prestataire.periode());
        verifierChevauchement(commande.locataire(), valeurs, prestataire.prestataireId(), periode);
        Budget.Affectation affectation = new Budget.Affectation(valeurs.site(), new Budget.Prestataire(
                new PrestataireId(prestataire.prestataireId()), prestataire.nom()), valeurs.exercice(), valeurs.devise(), periode);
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
        Optional<Optional<PeriodeService>> periode = exercice.flatMap(annee -> erreurs.champ(() -> periode(annee, saisie.periode())));
        erreurs.verifier();
        return new Valeurs(new SiteId(saisie.site().orElseThrow()), exercice.orElseThrow(), montants.orElseThrow(), devise.orElseThrow(),
                periode.orElseThrow());
    }

    /** Période saisie dans l'exercice, une borne absente prenant celle de l'exercice ; vide si aucune borne n'est saisie. */
    private static Optional<PeriodeService> periode(Exercice exercice, SaisirBudgetCommande.Periode saisie) {
        if (saisie.du().isEmpty() && saisie.au().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(PeriodeService.dans(exercice, saisie.du().orElse(exercice.du()), saisie.au().orElse(exercice.au())));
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

    /** Le prestataire demandé, s'il a desservi le site pendant au moins un jour de la période. */
    /** Le prestataire demandé, affecté au site pendant la période ; pour une personne d'un prestataire, le sien seulement (ADR 0195). */
    private AffectationFinanceVue prestataire(SaisirBudgetCommande commande, Valeurs valeurs) {
        return commande.saisie().prestataire().filter(services.portee()::voit).flatMap(demande -> sources.prestataires().affectations(commande.locataire(),
                        valeurs.exercice()).stream()
                        .filter(affecte -> affecte.siteId().equals(valeurs.site().valeur()) && affecte.prestataireId().equals(demande)
                                && affecte.periode().chevauche(valeurs.demandee()))
                        .findFirst())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("prestataireId", PRESTATAIRE_NON_AFFECTE));
    }

    /** Deux budgets d'un même site et exercice, de prestataires différents, ne se chevauchent pas (ADR 0173). */
    private void verifierChevauchement(LocataireId locataire, Valeurs valeurs, UUID prestataire, PeriodeService periode) {
        boolean chevauche = sources.budgets().budgets(locataire, new CriteresBudgets(Optional.of(valeurs.exercice()),
                        Optional.of(valeurs.site()), Optional.empty(), Optional.empty()), DU_SITE).elements().stream()
                .map(BudgetVue::lieu)
                .anyMatch(lieu -> !lieu.prestataireId().equals(prestataire) && lieu.periode().chevauche(periode));
        if (chevauche) {
            throw ValidationEchouee.surLeChamp("du", PeriodeService.PERIODES_CHEVAUCHANTES);
        }
    }
}
