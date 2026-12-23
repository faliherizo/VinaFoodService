package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DemandeMesure;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceBudgetIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.BudgetIndisponible;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Indicateur « Budget » (VF-52 ; EF-60 → EF-51, EF-52) : réalisé à date rapporté au budget au jour des sites comptés, en pourcentage
 * au dixième, devise de tenue, facteurs ; aucun budget : indisponible ; budget au jour nul : aucune mesure.
 */
class SourceBudgetIndicateurTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 15);
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID camp = UUID.randomUUID();
    private final UUID cafeteria = UUID.randomUUID();
    private final UUID sansBudget = UUID.randomUUID();
    private final List<BudgetSitePilotageVue> consommations = new ArrayList<>();
    private final List<LocalDate> jours = new ArrayList<>();
    private final SourceBudgetIndicateur source = new SourceBudgetIndicateur((tenant, sites, jour) -> {
        jours.add(jour);
        return List.copyOf(consommations);
    }, tenant -> tenant.equals(locataire) ? "EUR" : "CAD");

    private static BudgetSitePilotageVue budget(UUID site, String auJour, String realise) {
        return new BudgetSitePilotageVue(site, UUID.randomUUID(), 2026, new BudgetSitePilotageVue.Montants(new BigDecimal("1200.00"),
                new BigDecimal(auJour), new BigDecimal(realise), new BigDecimal("10.00"), new BigDecimal("100.00")), Optional.empty(),
                Optional.empty());
    }

    private MesureIndicateur mesurer(Set<UUID> sites) {
        return source.mesurer(new DemandeMesure(locataire, sites, ProfilTableau.GESTIONNAIRE, JOUR));
    }

    @Test
    void doitRapporterLeRealiseAuBudgetAuJourDesSitesComptes() {
        // Arrange
        consommations.add(budget(camp, "1000.00", "1100.00"));
        consommations.add(budget(cafeteria, "500.00", "250.00"));
        consommations.add(budget(UUID.randomUUID(), "999.00", "999.00"));

        // Act
        MesureIndicateur mesure = mesurer(Set.of(camp, cafeteria, sansBudget));

        // Assert
        assertThat(mesure.valeurs().valeur()).contains(new BigDecimal("90.0"));
        assertThat(mesure.valeurs().comparee()).isEmpty();
        assertThat(mesure.valeurs().estPartiel()).isFalse();
        assertThat(mesure.parSite()).containsOnly(java.util.Map.entry(camp, new BigDecimal("110.0")),
                java.util.Map.entry(cafeteria, new BigDecimal("50.0")));
        assertThat(mesure.devise()).contains("EUR");
        assertThat(mesure.facteurs()).containsExactly(new MesureIndicateur.Facteur("BUDGET_ANNUEL", new BigDecimal("2400.00")),
                new MesureIndicateur.Facteur("BUDGET_AU_JOUR", new BigDecimal("1500.00")),
                new MesureIndicateur.Facteur("REALISE", new BigDecimal("1350.00")),
                new MesureIndicateur.Facteur("ENGAGE", new BigDecimal("20.00")),
                new MesureIndicateur.Facteur("DISPONIBLE", new BigDecimal("200.00")),
                new MesureIndicateur.Facteur("SITES_AVEC_BUDGET", BigDecimal.valueOf(2)),
                new MesureIndicateur.Facteur("SITES_SANS_BUDGET", BigDecimal.ONE));
        assertThat(jours).containsExactly(JOUR);
    }

    @Test
    void doitArrondirAuDixiemeLePlusProche() {
        // Arrange
        consommations.add(budget(camp, "300.00", "100.00"));

        // Act
        MesureIndicateur mesure = mesurer(Set.of(camp));

        // Assert
        assertThat(mesure.valeurs().valeur()).contains(new BigDecimal("33.3"));
    }

    @Test
    void doitNeRienMesurerSansBudgetAuJour() {
        // Arrange
        consommations.add(budget(camp, "0.00", "0.00"));

        // Act
        MesureIndicateur mesure = mesurer(Set.of(camp));

        // Assert
        assertThat(mesure.valeurs().valeur()).isEmpty();
        assertThat(mesure.parSite()).isEmpty();
        assertThat(mesure.facteurs()).contains(new MesureIndicateur.Facteur("SITES_AVEC_BUDGET", BigDecimal.ONE));
    }

    @Test
    void doitSAnnoncerIndisponibleSansAucunBudgetDesSitesComptes() {
        // Arrange
        consommations.add(budget(UUID.randomUUID(), "100.00", "100.00"));

        // Act & Assert
        assertThatExceptionOfType(BudgetIndisponible.class).isThrownBy(() -> mesurer(Set.of(camp)))
                .extracting(BudgetIndisponible::code).isEqualTo("pilotage.indicateur.budget-absent");
    }

    @Test
    void doitExigerSesLectures() {
        // Act
        List<Throwable> refus = List.of(catchThrowable(() -> new SourceBudgetIndicateur(null, tenant -> "CAD")),
                catchThrowable(() -> new SourceBudgetIndicateur((tenant, sites, jour) -> List.of(), null)));

        // Assert
        assertThat(refus).allMatch(NullPointerException.class::isInstance);
    }
}
