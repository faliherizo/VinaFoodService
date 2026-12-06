package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModeVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPart;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPresences;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.CONTINGENT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DEBUT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER_1;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.POULET;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.RIZ;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.SAUTE;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.VOLAILLE;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des scénarios de simulation (ajout seul, relecture, liste paginée, décompte), contre la doublure et PostgreSQL (LSP). */
public interface ScenariosSimulationContrat {

    Instant CREATION = Instant.parse("2026-12-01T10:00:00Z");
    Variations TOUTES_LES_NATURES = new Variations(List.of(
            new RemplacementMets(Optional.of(DINER_1), POULET, SAUTE),
            new RemplacementMets(Optional.empty(), RIZ, SAUTE),
            new VariationPresences(ModeVariation.POURCENTAGE, new BigDecimal("12.5"), Optional.of(CONTINGENT)),
            new VariationPresences(ModeVariation.ABSOLU, new BigDecimal("-4"), Optional.empty()),
            new VariationPrix(VOLAILLE, new BigDecimal("-7.25")),
            new VariationPart(POULET, new BigDecimal("60"))));

    ScenarioSimulationRepository scenarios();

    ScenariosLecture lecture();

    /** Cycle existant de ce tenant (le scénario le référence). */
    CycleId cycle(LocataireId locataire);

    private static ScenarioSimulation scenario(LocataireId locataire, CycleId cycle, String nom, Instant le) {
        return new ScenarioSimulation(new ScenarioId(UUID.randomUUID()), locataire,
                new ScenarioSimulation.Definition(cycle, new NomScenario(nom), new Horizon(DEBUT, 7), TOUTES_LES_NATURES),
                new Acte(new Acteur("conseillere-essai"), le));
    }

    @Test
    default void doitRelireLaDefinitionEnregistreeAvecChaqueNatureDeVariation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        ScenarioSimulation scenario = scenario(locataire, cycle, "Toutes les natures", CREATION);
        scenarios().ajouter(scenario);

        // Act
        ScenarioSimulation relu = scenarios().charger(locataire, cycle, scenario.id()).orElseThrow();

        // Assert
        assertThat(relu.id()).isEqualTo(scenario.id());
        assertThat(relu.locataire()).isEqualTo(locataire);
        assertThat(relu.definition()).isEqualTo(scenario.definition());
        assertThat(relu.creation()).isEqualTo(scenario.creation());
    }

    @Test
    default void doitPublierLaVueDUnScenarioEnregistre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        ScenarioSimulation scenario = scenario(locataire, cycle, "Vue", CREATION);
        scenarios().ajouter(scenario);

        // Act
        ScenarioVue vue = lecture().scenario(locataire, cycle, scenario.id()).orElseThrow();

        // Assert
        assertThat(vue.resume()).isEqualTo(new ScenarioResumeVue(scenario.id().valeur(), "Vue", DEBUT, 7, 6, "conseillere-essai", CREATION));
        assertThat(vue.periode()).isEqualTo(new Horizon(DEBUT, 7));
        assertThat(vue.variations()).isEqualTo(TOUTES_LES_NATURES);
    }

    @Test
    default void doitListerLesScenariosDuCycleDuPlusRecentAuPlusAncienParPage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        scenarios().ajouter(scenario(locataire, cycle, "Ancien", CREATION));
        scenarios().ajouter(scenario(locataire, cycle, "Récent", CREATION.plusSeconds(60)));
        scenarios().ajouter(scenario(locataire, cycle, "Intermédiaire", CREATION.plusSeconds(30)));
        scenarios().ajouter(scenario(locataire, cycle(locataire), "Autre cycle", CREATION));

        // Act
        Page<ScenarioResumeVue> page = lecture().scenarios(locataire, cycle, new Pagination(1, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(ScenarioResumeVue::nom).containsExactly("Récent", "Intermédiaire");
    }

    @Test
    default void doitServirLaDernierePageDesScenarios() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        scenarios().ajouter(scenario(locataire, cycle, "Ancien", CREATION));
        scenarios().ajouter(scenario(locataire, cycle, "Récent", CREATION.plusSeconds(60)));

        // Act
        Page<ScenarioResumeVue> page = lecture().scenarios(locataire, cycle, new Pagination(2, 1));

        // Assert
        assertThat(page.elements()).extracting(ScenarioResumeVue::nom).containsExactly("Ancien");
    }

    @Test
    default void doitCompterLesScenariosDuCycleSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        scenarios().ajouter(scenario(locataire, cycle, "Premier", CREATION));
        scenarios().ajouter(scenario(locataire, cycle, "Second", CREATION));
        scenarios().ajouter(scenario(locataire, cycle(locataire), "Ailleurs", CREATION));

        // Act
        long nombre = scenarios().compter(locataire, cycle);

        // Assert
        assertThat(nombre).isEqualTo(2);
    }

    @Test
    default void doitTaireLeScenarioDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        ScenarioSimulation scenario = scenario(locataire, cycle, "Privé", CREATION);
        scenarios().ajouter(scenario);
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        Optional<ScenarioVue> vue = lecture().scenario(autre, cycle, scenario.id());

        // Assert
        assertThat(vue).isEmpty();
        assertThat(scenarios().charger(autre, cycle, scenario.id())).isEmpty();
        assertThat(scenarios().compter(autre, cycle)).isZero();
    }

    @Test
    default void doitTaireUnScenarioInconnuDuCycle() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);

        // Act
        Optional<ScenarioSimulation> relu = scenarios().charger(locataire, cycle, new ScenarioId(UUID.randomUUID()));

        // Assert
        assertThat(relu).isEmpty();
    }
}
