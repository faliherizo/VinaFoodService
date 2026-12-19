package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.menu.domaine.service.SimulateurScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Bilan;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DonneesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EffetVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatSimule;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Indicateur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IngredientParPortion;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModeVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepartitionObservee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPart;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPresences;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.CONTINGENT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DEBUT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER_2;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.GRAIN;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.LAIT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.POULET;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.RIZ;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.SAUTE;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.VOLAILLE;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.donnees;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.ingredient;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.menus;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.mets;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.pertes;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.presences;
import static org.assertj.core.api.Assertions.assertThat;

/** Calcul d'une simulation : bilan de référence, effet de chaque variation, caractère partiel (VF-20, ADR 0151). */
class SimulationDomaineTest {

    private final SimulateurScenario simulateur = new SimulateurScenario();

    private ResultatSimulation simuler(Variation... variations) {
        return simulateur.simuler(donnees(), new Variations(List.of(variations)));
    }

    private static VariationPresences presencesDuSite(ModeVariation mode, String valeur) {
        return new VariationPresences(mode, new BigDecimal(valeur), Optional.empty());
    }

    @Test
    void doitCalculerLeBilanDeReferenceDuCycleTelQuIlEst() {
        // Act
        Bilan reference = simuler().reference();

        // Assert
        assertThat(reference.indicateurs()).containsEntry(Indicateur.COUVERTS, new BigDecimal("30"))
                .containsEntry(Indicateur.PORTIONS, new BigDecimal("30.0"))
                .containsEntry(Indicateur.COUT_TOTAL, new BigDecimal("26.00"))
                .containsEntry(Indicateur.COUT_PAR_COUVERT, new BigDecimal("0.87"))
                .containsEntry(Indicateur.ACHATS_VALEUR, new BigDecimal("16.00"))
                .containsEntry(Indicateur.PERTES_PORTIONS, new BigDecimal("2.8"))
                .containsEntry(Indicateur.PERTES_VALEUR, new BigDecimal("2.55"));
        assertThat(reference.partiel()).isEqualTo(new Bilan.Partiel(false, false));
        assertThat(reference.portions()).containsEntry(POULET, new BigDecimal("25.0")).containsEntry(RIZ, new BigDecimal("5.0"));
        assertThat(reference.denrees().get(VOLAILLE).achat()).isEqualByComparingTo("3");
        assertThat(reference.denrees().get(GRAIN).stock()).isEqualByComparingTo("0");
    }

    @Test
    void doitRendreLeScenarioEgalALaReferenceSansVariation() {
        // Act
        ResultatSimulation resultat = simuler();

        // Assert
        assertThat(resultat.scenario()).isEqualTo(resultat.reference());
        assertThat(resultat.effets()).isEmpty();
        assertThat(resultat.ecart(Indicateur.COUT_TOTAL)).isEqualByComparingTo("0");
    }

    @Test
    void doitAjouterUnNombreDePersonnesAChaqueRepasDuSite() {
        // Act
        ResultatSimulation resultat = simuler(presencesDuSite(ModeVariation.ABSOLU, "10"));

        // Assert
        EffetVariation effet = resultat.effets().getFirst();
        assertThat(effet.rang()).isEqualTo(1);
        assertThat(effet.repasTouches()).isEqualTo(2);
        assertThat(effet.effets()).containsEntry(Indicateur.COUVERTS, new BigDecimal("20"))
                .containsEntry(Indicateur.COUT_TOTAL, new BigDecimal("16.00"));
        assertThat(resultat.scenario().valeur(Indicateur.COUVERTS)).isEqualByComparingTo("50");
    }

    @Test
    void doitFaireVarierLesPresencesDuSiteEnPourcentage() {
        // Act
        ResultatSimulation resultat = simuler(presencesDuSite(ModeVariation.POURCENTAGE, "50"));

        // Assert
        assertThat(resultat.scenario().valeur(Indicateur.COUVERTS)).isEqualByComparingTo("45");
        assertThat(resultat.scenario().portions()).containsEntry(RIZ, new BigDecimal("7.5"));
    }

    @Test
    void doitAppliquerUnPourcentageALEffectifDuContingentLesJoursOuIlEstPresent() {
        // Act
        ResultatSimulation resultat = simuler(new VariationPresences(ModeVariation.POURCENTAGE, new BigDecimal("50"),
                Optional.of(CONTINGENT)));

        // Assert
        assertThat(resultat.scenario().valeur(Indicateur.COUVERTS)).isEqualByComparingTo("34");
        assertThat(resultat.effets().getFirst().repasTouches()).isEqualTo(1);
    }

    @Test
    void doitAjouterDesPersonnesAuContingentSeulementLesJoursOuIlEstPresent() {
        // Act
        ResultatSimulation resultat = simuler(new VariationPresences(ModeVariation.ABSOLU, new BigDecimal("5"), Optional.of(CONTINGENT)));

        // Assert
        assertThat(resultat.scenario().valeur(Indicateur.COUVERTS)).isEqualByComparingTo("35");
    }

    @Test
    void doitRamenerDesPresencesNegativesAZeroEtUnCoutParCouvertNul() {
        // Act
        ResultatSimulation resultat = simuler(presencesDuSite(ModeVariation.ABSOLU, "-100"));

        // Assert
        assertThat(resultat.scenario().valeur(Indicateur.COUVERTS)).isEqualByComparingTo("0");
        assertThat(resultat.scenario().valeur(Indicateur.COUT_PAR_COUVERT)).isEqualByComparingTo("0");
        assertThat(resultat.scenario().valeur(Indicateur.COUT_TOTAL)).isEqualByComparingTo("0");
    }

    @Test
    void doitRemplacerUnMetsDansChaqueRepasDeLaPeriodeQuiLeSert() {
        // Act
        ResultatSimulation resultat = simuler(new RemplacementMets(Optional.empty(), POULET, SAUTE));

        // Assert
        assertThat(resultat.scenario().valeur(Indicateur.COUT_TOTAL)).isEqualByComparingTo("8.50");
        assertThat(resultat.effets().getFirst().effets()).containsEntry(Indicateur.COUT_TOTAL, new BigDecimal("-17.50"));
        assertThat(resultat.effets().getFirst().repasTouches()).isEqualTo(2);
        assertThat(resultat.scenario().portions()).doesNotContainKey(POULET).containsEntry(SAUTE, new BigDecimal("25.0"));
        assertThat(resultat.scenario().denrees()).containsKey(LAIT);
    }

    @Test
    void doitRemplacerUnMetsDansLeSeulRepasVise() {
        // Act
        ResultatSimulation resultat = simuler(new RemplacementMets(Optional.of(DINER_2), POULET, SAUTE));

        // Assert
        assertThat(resultat.scenario().valeur(Indicateur.COUT_TOTAL)).isEqualByComparingTo("12.00");
        assertThat(resultat.effets().getFirst().repasTouches()).isEqualTo(1);
    }

    @Test
    void doitLaisserUnRepasQuiSertDejaLeMetsPropose() {
        // Arrange
        RemplacementMets remplacement = new RemplacementMets(Optional.empty(), POULET, RIZ);

        // Act
        List<RecetteId> choix = remplacement.appliquer(List.of(POULET, RIZ));

        // Assert
        assertThat(choix).containsExactly(POULET, RIZ);
    }

    @Test
    void doitLaisserUnRepasQuiNeSertPasLeMetsRemplace() {
        // Arrange
        RemplacementMets remplacement = new RemplacementMets(Optional.empty(), SAUTE, RIZ);

        // Act
        List<RecetteId> choix = remplacement.appliquer(List.of(POULET));

        // Assert
        assertThat(choix).containsExactly(POULET);
    }

    @Test
    void doitFaireVarierLeCoutUnitaireDUneDenreeEtSesAchats() {
        // Act
        ResultatSimulation resultat = simuler(new VariationPrix(VOLAILLE, new BigDecimal("10")));

        // Assert
        assertThat(resultat.effets().getFirst().effets()).containsEntry(Indicateur.COUT_TOTAL, new BigDecimal("2.50"))
                .containsEntry(Indicateur.ACHATS_VALEUR, new BigDecimal("1.50"))
                .containsEntry(Indicateur.COUVERTS, new BigDecimal("0"));
    }

    @Test
    void doitComposerDeuxVariationsDuPrixDeLaMemeDenree() {
        // Arrange
        VariationPrix hausse = new VariationPrix(VOLAILLE, new BigDecimal("10"));

        // Act
        ResultatSimulation resultat = simuler(hausse, hausse);

        // Assert
        assertThat(resultat.scenario().valeur(Indicateur.COUT_TOTAL)).isEqualByComparingTo("31.25");
    }

    @Test
    void doitFixerLaPartDUnMetsEtPartagerLeResteEntreLesAutresChoix() {
        // Act
        ResultatSimulation resultat = simuler(new VariationPart(RIZ, new BigDecimal("80")));

        // Assert
        assertThat(resultat.scenario().portions()).containsEntry(RIZ, new BigDecimal("8.0")).containsEntry(POULET, new BigDecimal("22.0"));
        assertThat(resultat.effets().getFirst().repasTouches()).isEqualTo(1);
    }

    @Test
    void doitRamenerDesPartsFixeesQuiDepassentLeToutASaProportion() {
        // Arrange
        EtatSimule etat = new EtatSimule(Map.of(), List.of(), Map.of(), Map.of(POULET, new BigDecimal("0.7"), RIZ, new BigDecimal("0.6")));

        // Act
        Map<RecetteId, BigDecimal> parts = etat.partsDe(List.of(POULET, RIZ, SAUTE));

        // Assert
        assertThat(parts.get(SAUTE)).isEqualByComparingTo("0");
        assertThat(parts.get(POULET).add(parts.get(RIZ))).isEqualByComparingTo("1");
    }

    @Test
    void doitPartagerEgalementQuandToutesLesPartsFixeesSontNulles() {
        // Arrange
        EtatSimule etat = new EtatSimule(Map.of(), List.of(), Map.of(), Map.of(POULET, BigDecimal.ZERO, RIZ, BigDecimal.ZERO));

        // Act
        Map<RecetteId, BigDecimal> parts = etat.partsDe(List.of(POULET, RIZ));

        // Assert
        assertThat(parts.get(POULET)).isEqualByComparingTo("0.5");
        assertThat(parts.get(RIZ)).isEqualByComparingTo("0.5");
    }

    @Test
    void doitRamenerALeurProportionDesPartsQuiFixentTousLesChoixSansFaireLeTout() {
        // Arrange
        EtatSimule etat = new EtatSimule(Map.of(), List.of(), Map.of(), Map.of(POULET, new BigDecimal("0.2"), RIZ, new BigDecimal("0.3")));

        // Act
        Map<RecetteId, BigDecimal> parts = etat.partsDe(List.of(POULET, RIZ));

        // Assert
        assertThat(parts.get(POULET)).isEqualByComparingTo("0.4");
        assertThat(parts.get(RIZ)).isEqualByComparingTo("0.6");
    }

    @Test
    void doitDonnerToutLeRepasAUnMetsSeul() {
        // Arrange
        EtatSimule etat = new EtatSimule(Map.of(), List.of(), Map.of(), Map.of(POULET, new BigDecimal("0.2")));

        // Act
        Map<RecetteId, BigDecimal> parts = etat.partsDe(List.of(POULET));

        // Assert
        assertThat(parts).containsEntry(POULET, BigDecimal.ONE);
    }

    @Test
    void doitDireLeCoutPartielQuandUnMetsEstInconnu() {
        // Arrange
        Map<RecetteId, List<IngredientParPortion>> sansRiz = new HashMap<>(mets());
        sansRiz.remove(RIZ);

        // Act
        ResultatSimulation resultat = simulateur.simuler(donnees(sansRiz), Variations.AUCUNE);

        // Assert
        assertThat(resultat.reference().partiel().cout()).isTrue();
        assertThat(resultat.reference().valeur(Indicateur.COUT_TOTAL)).isEqualByComparingTo("25.00");
    }

    @Test
    void doitIgnorerLeBesoinDUnIngredientInconvertibleEtDireLeCoutPartiel() {
        // Arrange
        Map<RecetteId, List<IngredientParPortion>> lus = new HashMap<>(mets());
        lus.put(POULET, List.of(ingredient(VOLAILLE, null, "5")));

        // Act
        Bilan reference = simulateur.simuler(donnees(lus), Variations.AUCUNE).reference();

        // Assert
        assertThat(reference.partiel().cout()).isTrue();
        assertThat(reference.denrees()).doesNotContainKey(VOLAILLE);
    }

    @Test
    void doitDireLesAchatsPartielsQuandUneDenreeAAcheterNAPasDePrix() {
        // Arrange
        Map<RecetteId, List<IngredientParPortion>> lus = new HashMap<>(mets());
        lus.put(RIZ, List.of(ingredient(GRAIN, "0.1", null)));

        // Act
        Bilan reference = simulateur.simuler(donnees(lus), Variations.AUCUNE).reference();

        // Assert
        assertThat(reference.partiel()).isEqualTo(new Bilan.Partiel(true, true));
        assertThat(reference.valeur(Indicateur.ACHATS_VALEUR)).isEqualByComparingTo("15.00");
    }

    @Test
    void doitTenirLesAchatsCompletsQuandLeStockCouvreUneDenreeSansPrix() {
        // Arrange
        Map<RecetteId, List<IngredientParPortion>> lus = new HashMap<>(mets());
        lus.put(RIZ, List.of(ingredient(GRAIN, "0.1", null)));
        DonneesSimulation donnees = new DonneesSimulation(new DonneesSimulation.Cycle(menus(), DEBUT, new Horizon(DEBUT, 2)), presences(),
                lus, Map.of(VOLAILLE, new BigDecimal("2"), GRAIN, BigDecimal.TEN), pertes(), RepartitionObservee.aucune());

        // Act
        Bilan reference = simulateur.simuler(donnees, Variations.AUCUNE).reference();

        // Assert
        assertThat(reference.partiel()).isEqualTo(new Bilan.Partiel(true, false));
    }

    @Test
    void doitAttribuerLEcartAuxVariationsDansLeurOrdreSansReste() {
        // Act
        ResultatSimulation resultat = simuler(presencesDuSite(ModeVariation.POURCENTAGE, "15"), new RemplacementMets(Optional.empty(),
                POULET, SAUTE), new VariationPrix(GRAIN, new BigDecimal("-25")), new VariationPart(RIZ, new BigDecimal("30")));

        // Assert
        assertThat(Arrays.stream(Indicateur.values()).filter(indicateur -> resultat.effets().stream()
                .map(effet -> effet.effets().get(indicateur)).reduce(BigDecimal.ZERO, BigDecimal::add)
                .compareTo(resultat.ecart(indicateur)) != 0)).isEmpty();
        assertThat(resultat.effets()).extracting(EffetVariation::rang).containsExactly(1, 2, 3, 4);
    }
}
