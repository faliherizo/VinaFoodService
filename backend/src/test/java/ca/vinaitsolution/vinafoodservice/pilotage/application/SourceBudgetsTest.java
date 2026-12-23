package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BudgetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ContexteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceBudgets;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EcranAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Source « Budget » des alertes (VF-41, EF-51 → EF-47) : écart au budget au jour selon le seuil du tenant, dépassement annuel. */
class SourceBudgetsTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 15);
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SitePilotageVue camp = new SitePilotageVue(UUID.randomUUID(), "Camp Nord");
    private final SitePilotageVue cafeteria = new SitePilotageVue(UUID.randomUUID(), "Cafétéria");
    private final List<BudgetSitePilotageVue> consommations = new ArrayList<>();
    private final List<Set<UUID>> demandes = new ArrayList<>();
    private final BudgetsPilotage budgets = (tenant, sites, jour) -> {
        demandes.add(sites);
        return List.copyOf(consommations);
    };

    private BudgetSitePilotageVue budget(SitePilotageVue site, String disponible, Optional<String> ecart) {
        return new BudgetSitePilotageVue(site.id(), UUID.randomUUID(), 2026, new BudgetSitePilotageVue.Montants(new BigDecimal("1200.00"),
                new BigDecimal("1100.00"), new BigDecimal("1160.50"), new BigDecimal("40.00"), new BigDecimal(disponible)),
                ecart.map(BigDecimal::new), Optional.empty());
    }

    private ContexteAlertes contexte(SitePilotageVue... sites) {
        return new ContexteAlertes(locataire, List.of(sites), JOUR, ParametresAlertes.parDefaut(locataire), Map.of());
    }

    @Test
    void doitAvertirDUnRealiseAuMoinsAuSeuilAuDelaDuBudgetAuJourAvecSesFacteurs() {
        // Arrange
        BudgetSitePilotageVue vue = new BudgetSitePilotageVue(camp.id(), UUID.randomUUID(), 2026, new BudgetSitePilotageVue.Montants(
                new BigDecimal("1200.00"), new BigDecimal("1100.00"), new BigDecimal("1160.50"), new BigDecimal("0"),
                new BigDecimal("39.50")), Optional.of(new BigDecimal("5.5")), Optional.empty());
        consommations.add(vue);
        SourceBudgets source = new SourceBudgets(budgets);

        // Act
        List<Alerte> alertes = source.alertes(contexte(camp, cafeteria));

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.type()).isEqualTo(TypeAlerte.BUDGET);
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.AVERTISSEMENT);
            assertThat(alerte.siteId()).isEqualTo(camp.id());
            assertThat(alerte.objet().nature()).isEqualTo(NatureObjetAlerte.BUDGET);
            assertThat(alerte.objet().nature().ecran()).isEqualTo(EcranAlerte.BUDGETS);
            assertThat(alerte.objet().id()).isEqualTo(vue.budgetId());
            assertThat(alerte.objet().nom()).isEqualTo("Camp Nord");
            assertThat(alerte.echeance()).isEmpty();
            assertThat(alerte.facteurs()).containsExactly(new Alerte.Facteur("EXERCICE", "2026"),
                    new Alerte.Facteur("BUDGET_ANNUEL", "1200"), new Alerte.Facteur("BUDGET_AU_JOUR", "1100"),
                    new Alerte.Facteur("REALISE", "1160.5"), new Alerte.Facteur("ENGAGE", "0"), new Alerte.Facteur("DISPONIBLE", "39.5"),
                    new Alerte.Facteur("ECART_POURCENTAGE", "5.5"), new Alerte.Facteur("SEUIL_POURCENTAGE", "5"));
        });
        assertThat(demandes).containsExactly(Set.of(camp.id(), cafeteria.id()));
        assertThat(source.code()).isEqualTo("BUDGETS");
        assertThat(source.type()).isEqualTo(TypeAlerte.BUDGET);
        assertThat(source.permissions()).containsExactly("finance.budget.lire");
    }

    @Test
    void doitPorterLeRepereAuMoisPourQuUneAlerteAccuseeRevienneLeMoisSuivant() {
        // Arrange
        consommations.add(budget(camp, "10.00", Optional.of("12")));

        // Act
        List<Alerte> alertes = new SourceBudgets(budgets).alertes(contexte(camp));

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(alerte.constat().repere()).isEqualTo("2026-12");
        });
    }

    @Test
    void doitRendreCritiqueUnBudgetAnnuelDepasseMemeSansBudgetAuJour() {
        // Arrange
        consommations.add(budget(camp, "-0.01", Optional.empty()));

        // Act
        List<Alerte> alertes = new SourceBudgets(budgets).alertes(contexte(camp));

        // Assert
        assertThat(alertes).singleElement().satisfies(alerte -> {
            assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
            assertThat(alerte.facteurs()).extracting(Alerte.Facteur::code).doesNotContain("ECART_POURCENTAGE");
        });
    }

    @Test
    void doitTairePetitEcartSousLeBudgetOuSousLeSeuilEtSiteHorsContexte() {
        // Arrange
        consommations.add(budget(camp, "100.00", Optional.of("-30")));
        consommations.add(budget(cafeteria, "100.00", Optional.of("4.9")));
        consommations.add(budget(new SitePilotageVue(UUID.randomUUID(), "Ailleurs"), "-50.00", Optional.of("80")));
        consommations.add(budget(camp, "0.00", Optional.of("0")));

        // Act
        List<Alerte> alertes = new SourceBudgets(budgets).alertes(contexte(camp, cafeteria));

        // Assert
        assertThat(alertes).isEmpty();
    }

    @Test
    void doitExigerSesDonnees() {
        // Arrange
        BigDecimal un = BigDecimal.ONE;

        List<ThrowingCallable> donnees = List.of(
                () -> new SourceBudgets(null),
                () -> new BudgetSitePilotageVue(null, UUID.randomUUID(), 2026, new BudgetSitePilotageVue.Montants(un, un, un, un, un), Optional.empty(),
                        Optional.empty()),
                () -> new BudgetSitePilotageVue(UUID.randomUUID(), null, 2026, new BudgetSitePilotageVue.Montants(un, un, un, un, un), Optional.empty(),
                        Optional.empty()),
                () -> new BudgetSitePilotageVue(UUID.randomUUID(), UUID.randomUUID(), 2026, null, Optional.empty(), Optional.empty()),
                () -> new BudgetSitePilotageVue(UUID.randomUUID(), UUID.randomUUID(), 2026, new BudgetSitePilotageVue.Montants(un, un, un, un, un), null,
                        Optional.empty()),
                () -> new BudgetSitePilotageVue(UUID.randomUUID(), UUID.randomUUID(), 2026, new BudgetSitePilotageVue.Montants(un, un, un, un, un),
                        Optional.empty(), null),
                () -> new BudgetSitePilotageVue.Montants(null, un, un, un, un),
                () -> new BudgetSitePilotageVue.Montants(un, null, un, un, un),
                () -> new BudgetSitePilotageVue.Montants(un, un, null, un, un),
                () -> new BudgetSitePilotageVue.Montants(un, un, un, null, un),
                () -> new BudgetSitePilotageVue.Montants(un, un, un, un, null));

        // Act
        List<Throwable> refus = donnees.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(11).allMatch(NullPointerException.class::isInstance);
    }
}
