package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Consommation du budget d'un site (VF-41, EF-51 → EF-47 ; ADR 0169) : réalisé d'au moins le seuil du tenant en pourcentage au-delà
 * du budget au jour (critique au double), ou budget annuel déjà dépassé (disponible négatif, critique). Un réalisé sous le budget au
 * jour n'alerte pas. Repère : le mois, pour qu'une alerte accusée revienne le mois suivant si le dépassement persiste, suivi du
 * prestataire pour la seule part d'un prestataire (ADR 0195) : la part et le site entier sont deux mesures, chacune ses accusés. Facteurs :
 * exercice, budget annuel, budget au jour, réalisé, engagé, disponible, écart et seuil.
 */
public record SourceBudgets(BudgetsPilotage budgets) implements SourceAlertes {

    static final String LECTURE_BUDGET = "finance.budget.lire";
    static final String EXERCICE = "EXERCICE";
    static final String BUDGET_ANNUEL = "BUDGET_ANNUEL";
    static final String BUDGET_AU_JOUR = "BUDGET_AU_JOUR";
    static final String REALISE = "REALISE";
    static final String ENGAGE = "ENGAGE";
    static final String DISPONIBLE = "DISPONIBLE";
    private static final DateTimeFormatter MOIS = DateTimeFormatter.ofPattern("uuuu-MM");

    public SourceBudgets {
        Objects.requireNonNull(budgets, "budgets");
    }

    @Override
    public String code() {
        return "BUDGETS";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.BUDGET;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_BUDGET);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        Map<UUID, SitePilotageVue> sites = contexte.sites().stream().collect(Collectors.toMap(SitePilotageVue::id, Function.identity()));
        return budgets.consommations(contexte.locataire(), sites.keySet(), contexte.aujourdhui()).stream()
                .filter(budget -> sites.containsKey(budget.siteId()))
                .flatMap(budget -> alerte(budget, sites.get(budget.siteId()), contexte).stream()).toList();
    }

    private Optional<Alerte> alerte(BudgetSitePilotageVue budget, SitePilotageVue site, ContexteAlertes contexte) {
        int seuil = contexte.seuil(type());
        Optional<GraviteAlerte> gravite = gravite(budget, seuil);
        String repere = contexte.aujourdhui().format(MOIS) + budget.partDe().map(prestataire -> "/" + prestataire).orElse("");
        return gravite.map(niveau -> new Alerte(new Alerte.Constat(type(), niveau, repere), site.id(),
                new Alerte.Objet(NatureObjetAlerte.BUDGET, budget.budgetId(), site.nom()), Optional.empty(), facteurs(budget, seuil)));
    }

    /** Dépassement du budget annuel : critique ; sinon l'écart positif au budget au jour, selon le seuil. */
    static Optional<GraviteAlerte> gravite(BudgetSitePilotageVue budget, int seuil) {
        if (budget.montants().disponible().signum() < 0) {
            return Optional.of(GraviteAlerte.CRITIQUE);
        }
        return budget.ecart().filter(ecart -> ecart.signum() > 0).flatMap(ecart -> PolitiqueGraviteAlertes.selonEcart(ecart, seuil));
    }

    private static List<Alerte.Facteur> facteurs(BudgetSitePilotageVue budget, int seuil) {
        BudgetSitePilotageVue.Montants montants = budget.montants();
        FacteursAlerte facteurs = new FacteursAlerte().entier(EXERCICE, budget.exercice())
                .nombre(BUDGET_ANNUEL, montants.budgetAnnuel()).nombre(BUDGET_AU_JOUR, montants.budgetAuJour())
                .nombre(REALISE, montants.realise()).nombre(ENGAGE, montants.engage()).nombre(DISPONIBLE, montants.disponible());
        budget.ecart().ifPresent(ecart -> facteurs.nombre(FacteursAlerte.ECART_POURCENTAGE, ecart));
        return facteurs.entier(FacteursAlerte.SEUIL_POURCENTAGE, seuil).liste();
    }
}
