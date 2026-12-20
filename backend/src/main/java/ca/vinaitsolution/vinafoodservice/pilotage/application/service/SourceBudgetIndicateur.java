package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DevisePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.BudgetIndisponible;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Indicateur « Budget » du tableau de bord (VF-52 ; EF-60 → EF-51, EF-52 ; ADR 0180) : réalisé à date des sites comptés rapporté
 * à leur budget au jour (budget approuvé de l'exercice réparti au prorata des jours écoulés, somme des budgets des prestataires d'un
 * site, VF-45), en pourcentage. Mesuré par la consommation publiée par la finance, dans sa devise de tenue (VF-44). Facteurs :
 * budget annuel, budget au jour, réalisé, engagé, disponible, sites avec et sans budget. Aucun budget approuvé : indisponible
 * ({@link BudgetIndisponible}) ; budget au jour nul (premier jour de l'exercice) : aucune mesure.
 */
public record SourceBudgetIndicateur(BudgetsPilotage budgets, DevisePilotage devise) implements SourceIndicateur {

    static final String BUDGET_ANNUEL = "BUDGET_ANNUEL";
    static final String BUDGET_AU_JOUR = "BUDGET_AU_JOUR";
    static final String REALISE = "REALISE";
    static final String ENGAGE = "ENGAGE";
    static final String DISPONIBLE = "DISPONIBLE";
    static final String SITES_AVEC_BUDGET = "SITES_AVEC_BUDGET";
    static final String SITES_SANS_BUDGET = "SITES_SANS_BUDGET";
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public SourceBudgetIndicateur {
        Objects.requireNonNull(budgets, "budgets");
        Objects.requireNonNull(devise, "devise");
    }

    @Override
    public MesureIndicateur mesurer(DemandeMesure demande) {
        List<BudgetSitePilotageVue> lus = budgets.consommations(demande.locataire(), demande.sites(), demande.aujourdhui()).stream()
                .filter(budget -> demande.sites().contains(budget.siteId())).toList();
        if (lus.isEmpty()) {
            throw new BudgetIndisponible();
        }
        BudgetSitePilotageVue.Montants total = new BudgetSitePilotageVue.Montants(somme(lus, BudgetSitePilotageVue.Montants::budgetAnnuel),
                somme(lus, BudgetSitePilotageVue.Montants::budgetAuJour), somme(lus, BudgetSitePilotageVue.Montants::realise),
                somme(lus, BudgetSitePilotageVue.Montants::engage), somme(lus, BudgetSitePilotageVue.Montants::disponible));
        Map<UUID, BigDecimal> parSite = new LinkedHashMap<>();
        lus.forEach(budget -> taux(budget.montants()).ifPresent(taux -> parSite.put(budget.siteId(), taux)));
        return new MesureIndicateur(new MesureIndicateur.Valeurs(taux(total), Optional.empty(), false),
                facteurs(total, lus.size(), demande.sites().size() - lus.size()), parSite, Optional.of(devise.devise(demande.locataire())));
    }

    /** Réalisé en pourcentage du budget au jour, au dixième ; vide sans budget au jour. */
    static Optional<BigDecimal> taux(BudgetSitePilotageVue.Montants montants) {
        if (montants.budgetAuJour().signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(montants.realise().multiply(CENT).divide(montants.budgetAuJour(), 1, RoundingMode.HALF_UP));
    }

    private static BigDecimal somme(List<BudgetSitePilotageVue> lus, Function<BudgetSitePilotageVue.Montants, BigDecimal> montant) {
        return lus.stream().map(budget -> montant.apply(budget.montants())).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<MesureIndicateur.Facteur> facteurs(BudgetSitePilotageVue.Montants total, int avecBudget, int sansBudget) {
        return List.of(new MesureIndicateur.Facteur(BUDGET_ANNUEL, total.budgetAnnuel()),
                new MesureIndicateur.Facteur(BUDGET_AU_JOUR, total.budgetAuJour()), new MesureIndicateur.Facteur(REALISE, total.realise()),
                new MesureIndicateur.Facteur(ENGAGE, total.engage()), new MesureIndicateur.Facteur(DISPONIBLE, total.disponible()),
                new MesureIndicateur.Facteur(SITES_AVEC_BUDGET, BigDecimal.valueOf(avecBudget)),
                new MesureIndicateur.Facteur(SITES_SANS_BUDGET, BigDecimal.valueOf(sansBudget)));
    }
}
