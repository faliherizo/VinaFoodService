package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.api.ScenarioSurveillance;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.InventairesPublies;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurveillanceInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.EtatInventairePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionSurveilleeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Surveillance de l'inventaire publiée au pilotage sur PostgreSQL réel (VF-34b, ADR 0163) : chaque source lue en une requête pour
 * tous les sites demandés, lignes regroupées par site, borne appliquée par site ; un site mal formé ou sans ligne est absent, aucun
 * site lisible ne rend rien.
 */
class SurveillanceInventairePublieeAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private Horloge horloge;
    @Autowired
    private SurveillanceInventairePubliee surveillance;
    @Autowired
    private InventairesPublies inventaires;
    @Autowired
    private LotsLecture lots;
    private ScenarioSurveillance scenario;
    private LocataireId locataire;
    private LocalDate aujourdhui;
    private Instant le;
    private final String autreSite = UUID.randomUUID().toString();

    @BeforeEach
    void monterLInventaire() throws Exception {
        le = horloge.maintenant().minus(1, ChronoUnit.HOURS);
        aujourdhui = horloge.aujourdhui();
        scenario = new ScenarioSurveillance(mvc, entrees).monter(le);
        locataire = new LocataireId(scenario.locataire());
    }

    @Test
    void doitRendreLesLotsAEcheanceDesSeulsSitesQuiEnOntSansSiteMalForme() {
        // Arrange
        scenario.lot("3", aujourdhui.plusDays(1), le);
        scenario.lot("4", aujourdhui.plusDays(30), le);

        // Act
        Map<String, List<LotEcheancePublieVue>> aEcheance = surveillance.lotsAEcheance(locataire, Set.of(scenario.site(), autreSite,
                "pas-un-site"), aujourdhui.plusDays(2));

        // Assert
        assertThat(aEcheance).containsOnlyKeys(scenario.site());
        assertThat(aEcheance.get(scenario.site())).singleElement().satisfies(lot -> {
            assertThat(lot.nomDenree()).isEqualTo("Farine tout usage");
            assertThat(lot.peremption()).isEqualTo(aujourdhui.plusDays(1));
        });
    }

    @Test
    void doitBornerLesLotsAEcheanceParSiteEnGardantLesPremiersPerimes() {
        // Arrange
        scenario.lot("3", aujourdhui.plusDays(2), le);
        scenario.lot("4", aujourdhui.plusDays(1), le);
        SiteId site = new SiteId(UUID.fromString(scenario.site()));

        // Act
        Map<SiteId, List<LotLuVue>> aEcheance = lots.lotsAEcheance(locataire, Set.of(site), aujourdhui.plusDays(2), 1);

        // Assert
        assertThat(aEcheance.get(site)).singleElement()
                .satisfies(lot -> assertThat(lot.peremption()).contains(aujourdhui.plusDays(1)));
    }

    @Test
    void doitRendreLesCongelationsAEcheanceDuSite() throws Exception {
        // Arrange
        scenario.congeler("2", aujourdhui.minusDays(6));

        // Act
        Map<String, List<CongelationEcheancePublieVue>> aEcheance = surveillance.congelationsAEcheance(locataire,
                Set.of(scenario.site(), autreSite), aujourdhui.plusDays(2));

        // Assert
        assertThat(aEcheance).containsOnlyKeys(scenario.site());
        assertThat(aEcheance.get(scenario.site())).singleElement()
                .satisfies(congelation -> assertThat(congelation.restante()).isEqualByComparingTo("2"));
    }

    @Test
    void doitRendreLesPositionsSuiviesAvecLeurDernierCompte() throws Exception {
        // Arrange
        scenario.lot("5", aujourdhui.plusDays(30), le);
        scenario.compter("4");
        SurveillanceInventairePubliee.Selection selection = new SurveillanceInventairePubliee.Selection(
                Set.of(UUID.fromString(scenario.farine())), Optional.empty());

        // Act
        Map<String, List<PositionSurveilleeVue>> positions = surveillance.positions(locataire, Set.of(scenario.site(), autreSite),
                selection);

        // Assert
        assertThat(positions).containsOnlyKeys(scenario.site());
        assertThat(positions.get(scenario.site())).singleElement().satisfies(position -> {
            assertThat(position.nom()).isEqualTo("Farine tout usage");
            assertThat(position.dernierCompte()).hasValueSatisfying(compte -> assertThat(compte.quantite()).isEqualByComparingTo("4"));
        });
    }

    @Test
    void doitNeRienLireSansSiteLisible() {
        // Arrange
        Set<String> malFormes = Set.of("pas-un-site");
        SurveillanceInventairePubliee.Selection selection = new SurveillanceInventairePubliee.Selection(Set.of(), Optional.empty());

        // Act
        List<Map<String, ? extends List<?>>> lus = List.of(surveillance.lotsAEcheance(locataire, malFormes, aujourdhui),
                surveillance.congelationsAEcheance(locataire, malFormes, aujourdhui),
                surveillance.positions(locataire, malFormes, selection));

        // Assert
        assertThat(lus).allSatisfy(parSite -> assertThat(parSite).isEmpty());
    }

    @Test
    void doitRendreUnEtatPourChaqueSiteDemandeMemeSansInventaire() {
        // Arrange
        scenario.lot("5", aujourdhui.plusDays(30), le);
        UUID site = UUID.fromString(scenario.site());
        UUID vide = UUID.fromString(autreSite);

        // Act
        List<EtatInventairePublieVue> etats = inventaires.etats(locataire, Set.of(site, vide));

        // Assert
        assertThat(etats).extracting(EtatInventairePublieVue::siteId).containsExactlyInAnyOrder(site, vide);
        assertThat(etats).filteredOn(etat -> etat.siteId().equals(site)).singleElement()
                .satisfies(etat -> assertThat(etat.nombreDenrees()).isEqualTo(1));
        assertThat(etats).filteredOn(etat -> etat.siteId().equals(vide)).singleElement()
                .satisfies(etat -> assertThat(etat.valeur()).isEqualByComparingTo(BigDecimal.ZERO));
    }
}
