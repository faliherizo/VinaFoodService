package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondScenariosAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioNonAdmis;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioSansChangement;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.SimulationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BesoinDenree;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Bilan;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Indicateur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModeVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasCalcule;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TauxPertes;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPart;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPresences;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.CONTINGENT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DEBUT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER_1;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER_2;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.POULET;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.RIZ;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.SAUTE;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.VOLAILLE;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.donnees;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.menus;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.presences;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valeurs, scénario enregistré et exceptions de la simulation (VF-20, ADR 0151). */
class SimulationValeursTest {

    private static ScenarioSimulation scenario(Variation... variations) {
        return new ScenarioSimulation(new ScenarioId(UUID.randomUUID()), new LocataireId(UUID.randomUUID()),
                new ScenarioSimulation.Definition(new CycleId(UUID.randomUUID()), new NomScenario("Semaine chargée"), new Horizon(DEBUT, 2),
                        new Variations(List.of(variations))), new Acte(new Acteur("conseillere"), Instant.EPOCH));
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", ""})
    void doitRefuserUnNomDeScenarioBlanc(String nom) {
        // Act & Assert
        assertThatThrownBy(() -> new NomScenario(nom)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnNomDeScenarioAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> new NomScenario(null)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnNomDeScenarioTropLong() {
        // Act & Assert
        assertThatThrownBy(() -> new NomScenario("x".repeat(NomScenario.LONGUEUR_MAXIMALE + 1))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRetirerLesBlancsDuNomDeScenario() {
        // Act
        NomScenario nom = new NomScenario("  Arrivée de 40 travailleurs ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Arrivée de 40 travailleurs");
    }

    @ParameterizedTest
    @CsvSource({"POURCENTAGE, -101", "POURCENTAGE, 301", "ABSOLU, -5001", "ABSOLU, 5001", "ABSOLU, 2.5"})
    void doitRefuserUneVariationDesPresencesHorsBornes(ModeVariation mode, String valeur) {
        // Act & Assert
        assertThatThrownBy(() -> new VariationPresences(mode, new BigDecimal(valeur), Optional.empty()))
                .isInstanceOf(ValidationEchouee.class);
    }

    @ParameterizedTest
    @CsvSource({"POURCENTAGE, 12.5", "ABSOLU, 40.0", "POURCENTAGE, -100", "ABSOLU, 5000"})
    void doitAdmettreUneVariationDesPresencesDansSesBornes(ModeVariation mode, String valeur) {
        // Act
        VariationPresences variation = new VariationPresences(mode, new BigDecimal(valeur), Optional.empty());

        // Assert
        assertThat(variation.nature()).isEqualTo(VariationPresences.NATURE);
    }

    @Test
    void doitLaisserLesPresencesDUnRepasSansLeContingent() {
        // Arrange
        VariationPresences variation = new VariationPresences(ModeVariation.POURCENTAGE, BigDecimal.TEN, Optional.of(CONTINGENT));

        // Act
        BigDecimal presences = variation.appliquer(BigDecimal.TEN, Map.of(CONTINGENT, 0));

        // Assert
        assertThat(presences).isEqualByComparingTo("10");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-91", "501"})
    void doitRefuserUneVariationDePrixHorsBornes(String pourcentage) {
        // Act & Assert
        assertThatThrownBy(() -> new VariationPrix(VOLAILLE, new BigDecimal(pourcentage))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitTraduireUneVariationDePrixEnFacteur() {
        // Act
        VariationPrix variation = new VariationPrix(VOLAILLE, new BigDecimal("-90"));

        // Assert
        assertThat(variation.facteur()).isEqualByComparingTo("0.1");
        assertThat(variation.nature()).isEqualTo(VariationPrix.NATURE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "100.5"})
    void doitRefuserUnePartHorsBornes(String pourcentage) {
        // Act & Assert
        assertThatThrownBy(() -> new VariationPart(POULET, new BigDecimal(pourcentage))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitTraduireUnePartEnFraction() {
        // Act
        VariationPart variation = new VariationPart(POULET, new BigDecimal("100"));

        // Assert
        assertThat(variation.part()).isEqualByComparingTo("1");
        assertThat(variation.nature()).isEqualTo(VariationPart.NATURE);
    }

    @Test
    void doitRefuserDeRemplacerUnMetsParLuiMeme() {
        // Act & Assert
        assertThatThrownBy(() -> new RemplacementMets(Optional.empty(), POULET, POULET)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitViserUnSeulRepasOuTous() {
        // Arrange
        RemplacementMets vise = new RemplacementMets(Optional.of(DINER_1), POULET, SAUTE);

        // Act
        boolean visesTous = new RemplacementMets(Optional.empty(), POULET, SAUTE).vise(DINER_2);

        // Assert
        assertThat(visesTous).isTrue();
        assertThat(vise.vise(DINER_1)).isTrue();
        assertThat(vise.vise(DINER_2)).isFalse();
        assertThat(vise.nature()).isEqualTo(RemplacementMets.NATURE);
    }

    @Test
    void doitRefuserPlusDeDixVariations() {
        // Arrange
        List<Variation> onze = Collections.nCopies(Variations.MAXIMUM + 1, new VariationPrix(VOLAILLE, BigDecimal.ONE));

        // Act & Assert
        assertThatThrownBy(() -> new Variations(onze)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitDireSiUnPrixVarieEtNommerLesRemplacements() {
        // Arrange
        RemplacementMets remplacement = new RemplacementMets(Optional.empty(), POULET, SAUTE);

        // Act
        Variations variations = new Variations(List.of(new VariationPrix(VOLAILLE, BigDecimal.ONE), remplacement));

        // Assert
        assertThat(variations.varieUnPrix()).isTrue();
        assertThat(variations.remplacements()).containsExactly(remplacement);
        assertThat(Variations.AUCUNE.varieUnPrix()).isFalse();
    }

    @Test
    void doitRetomberSurLeTauxDuSitePourUnMetsPeuObserve() {
        // Arrange
        TauxPertes taux = new TauxPertes(Map.of(POULET, new BigDecimal("0.1")), new BigDecimal("0.05"));

        // Act
        BigDecimal duRiz = taux.taux(RIZ);

        // Assert
        assertThat(duRiz).isEqualByComparingTo("0.05");
        assertThat(TauxPertes.AUCUN.taux(POULET)).isEqualByComparingTo("0");
    }

    @Test
    void doitLireLesPresencesEtLesEffectifsPrevus() {
        // Act
        Map<UUID, Integer> effectifs = presences().effectifs(DEBUT.plusDays(1));

        // Assert
        assertThat(effectifs).isEmpty();
        assertThat(presences().effectifs(DEBUT)).containsEntry(CONTINGENT, 8);
        assertThat(PresencesPrevues.AUCUNE.repas()).isEmpty();
    }

    @Test
    void doitConnaitreLesMetsChiffresEtLeStockDesDenrees() {
        // Act
        boolean connu = donnees().connait(POULET);

        // Assert
        assertThat(connu).isTrue();
        assertThat(donnees().connait(new RecetteId(UUID.randomUUID()))).isFalse();
        assertThat(donnees().stock(UUID.randomUUID())).isEqualByComparingTo("0");
    }

    @Test
    void doitArrondirLeBesoinEtCalculerLAchatAuDelaDuStock() {
        // Act
        BesoinDenree besoin = BesoinDenree.de(new BigDecimal("1.23456"), new BigDecimal("2"));

        // Assert
        assertThat(besoin).isEqualTo(new BesoinDenree(new BigDecimal("1.235"), new BigDecimal("2.000"), new BigDecimal("0.000")));
    }

    @Test
    void doitNormaliserLEmpreinteDUnRepas() {
        // Act
        RepasCalcule empreinte = new RepasCalcule(10, Map.of(POULET, new BigDecimal("5.00")), new BigDecimal("5.000"));

        // Assert
        assertThat(empreinte).isEqualTo(new RepasCalcule(10, Map.of(POULET, new BigDecimal("5")), new BigDecimal("5")));
    }

    @Test
    void doitValoirZeroPourUnIndicateurAbsentDuBilan() {
        // Arrange
        Bilan vide = new Bilan(Map.of(), new Bilan.Partiel(false, false), Map.of(), Map.of(), Map.of());

        // Act
        BigDecimal couverts = vide.valeur(Indicateur.COUVERTS);

        // Assert
        assertThat(couverts).isEqualByComparingTo("0");
    }

    @Test
    void doitDireLesIndicateursEnMontant() {
        // Act
        List<Indicateur> montants = Stream.of(Indicateur.values()).filter(Indicateur::estMonetaire).toList();

        // Assert
        assertThat(montants).containsExactly(Indicateur.COUT_TOTAL, Indicateur.COUT_PAR_COUVERT, Indicateur.ACHATS_VALEUR,
                Indicateur.PERTES_VALEUR);
    }

    @Test
    void doitRendreLesRepasDontLesChoixChangentAvecLesRemplacementsDuScenario() {
        // Arrange
        ScenarioSimulation scenario = scenario(new VariationPrix(VOLAILLE, BigDecimal.ONE), new RemplacementMets(Optional.empty(), POULET,
                SAUTE));

        // Act
        SortedMap<RepasDuCycle, List<RecetteId>> changements = scenario.changements(menus(), DEBUT);

        // Assert
        assertThat(changements).containsEntry(DINER_1, List.of(SAUTE, RIZ)).containsEntry(DINER_2, List.of(SAUTE)).hasSize(2);
    }

    @Test
    void doitNeRienChangerSansRemplacement() {
        // Arrange
        ScenarioSimulation scenario = scenario(new VariationPresences(ModeVariation.ABSOLU, BigDecimal.TEN, Optional.empty()));

        // Act
        SortedMap<RepasDuCycle, List<RecetteId>> changements = scenario.changements(menus(), DEBUT);

        // Assert
        assertThat(changements).isEmpty();
        assertThat(scenario.definition().nom().valeur()).isEqualTo("Semaine chargée");
        assertThat(scenario.creation().par().sujet()).isEqualTo("conseillere");
        assertThat(scenario.id()).isNotNull();
        assertThat(scenario.locataire()).isNotNull();
    }

    @Test
    void doitComposerLesMenusDuCycleApresLesChangements() {
        // Act
        MenusCycle apres = ScenarioSimulation.apres(menus(), Map.of(DINER_2, List.of(SAUTE)));

        // Assert
        assertThat(apres.choix(DINER_2)).containsExactly(SAUTE);
        assertThat(apres.choix(DINER_1)).containsExactly(POULET, RIZ);
        assertThat(apres.choix(new RepasDuCycle(3, DINER))).isEmpty();
    }

    @Test
    void doitNommerChaqueRefusDeLaSimulationParSonCode() {
        // Act
        List<String> codes = Stream.<ExceptionMetier>of(new ScenarioIntrouvable(), new SimulationTropVaste(), new ScenarioSansChangement(),
                new ScenarioNonAdmis(), new PlafondScenariosAtteint()).map(ExceptionMetier::code).toList();

        // Assert
        assertThat(codes).containsExactly(ScenarioIntrouvable.CODE, SimulationTropVaste.CODE, ScenarioSansChangement.CODE,
                ScenarioNonAdmis.CODE, PlafondScenariosAtteint.CODE);
    }
}
