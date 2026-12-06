package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueIngredientsCommuns;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueMetsApprecies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueReemploiSurplus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReemploiIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SurplusAReemployer;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RecommandationFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Stratégies de recommandation : réemploi des surplus (EF-48), ingrédients communs (EF-49), mets appréciés (EF-26) — ADR 0143. */
class StrategiesRecommandationTest {

    private static final LocalDate DEBUT = RecommandationFabrique.DEBUT;
    private static final TypeRepasId DINER = CompositionFabrique.typeRepas();
    private static final TypeRepasId SOUPER = CompositionFabrique.typeRepas();
    private static final RepasDuCycle JOUR1 = new RepasDuCycle(1, DINER);
    private static final RepasDuCycle JOUR2 = new RepasDuCycle(2, DINER);
    private static final RepasDuCycle JOUR3 = new RepasDuCycle(3, DINER);

    private final TypePlatId plat = CompositionFabrique.typePlat();
    private final TypePlatId dessert = CompositionFabrique.typePlat();
    private final RecetteId saute = CompositionFabrique.recette();
    private final RecetteId ragout = CompositionFabrique.recette();
    private final RecetteId pouding = CompositionFabrique.recette();
    private final RecetteId sansType = CompositionFabrique.recette();

    // Réemploi des surplus (EF-48)

    @Test
    void doitProposerLeSurplusAuPremierRepasQuiServLeMemeMets() {
        // Arrange
        SurplusAReemployer surplus = RecommandationFabrique.surplus(saute, DEBUT, DEBUT.plusDays(3));
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR1, List.of(saute), JOUR2,
                List.of(saute)))).mets(RecommandationFabrique.mets(saute, plat)).surplus(surplus);

        // Act
        Recommandations recommandations = new PolitiqueReemploiSurplus().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).singleElement().satisfies(proposition -> {
            assertThat(proposition.repas().date()).isEqualTo(DEBUT.plusDays(1));
            assertThat(proposition.estDatee()).isTrue();
            assertThat(proposition.facteurs()).contains(new Facteur("memeMets", "true"), new Facteur("surplusPortions", "12"));
        });
    }

    @Test
    void doitProposerLeSurplusAuLieuDUnMetsDuMemeType() {
        // Arrange
        SurplusAReemployer surplus = RecommandationFabrique.surplus(saute, DEBUT, DEBUT.plusDays(3));
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR2, List.of(pouding, ragout))))
                .mets(RecommandationFabrique.mets(saute, plat), RecommandationFabrique.mets(ragout, plat),
                        RecommandationFabrique.mets(pouding, dessert)).surplus(surplus);

        // Act
        Recommandations recommandations = new PolitiqueReemploiSurplus().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).extracting(Proposition::remplace, Proposition::propose)
                .containsExactly(tuple(Optional.of(ragout), saute));
    }

    @Test
    void doitConseillerDeCongelerLeSurplusSansRepasAvantSaLimite() {
        // Arrange
        SurplusAReemployer surplus = RecommandationFabrique.surplus(saute, DEBUT, DEBUT.plusDays(1));
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR1, List.of(saute), JOUR3,
                List.of(saute)))).mets(RecommandationFabrique.mets(saute, plat)).surplus(surplus);

        // Act
        Recommandations recommandations = new PolitiqueReemploiSurplus().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.introuvables()).extracting(ReemploiIntrouvable::surplus, ReemploiIntrouvable::congelerAvant)
                .containsExactly(tuple(surplus.id(), DEBUT.plusDays(1)));
    }

    @Test
    void doitTrouverSansReemploiUnSurplusNonTypeQueLeCycleNeSertPas() {
        // Arrange
        SurplusAReemployer surplus = RecommandationFabrique.surplus(saute, DEBUT, DEBUT.plusDays(3));
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR2, List.of(ragout))))
                .mets(RecommandationFabrique.nonType(saute), RecommandationFabrique.mets(ragout, plat)).surplus(surplus);

        // Act
        Recommandations recommandations = new PolitiqueReemploiSurplus().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.introuvables()).singleElement().extracting(ReemploiIntrouvable::facteurs)
                .asList().contains(new Facteur("repasExamines", "1"));
    }

    @Test
    void doitTrouverSansReemploiUnSurplusDontAucunMetsNEstDuMemeType() {
        // Arrange
        SurplusAReemployer surplus = RecommandationFabrique.surplus(saute, DEBUT, DEBUT.plusDays(3));
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR2, List.of(pouding))))
                .mets(RecommandationFabrique.mets(saute, plat), RecommandationFabrique.mets(pouding, dessert)).surplus(surplus);

        // Act
        Recommandations recommandations = new PolitiqueReemploiSurplus().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitEcarterLesJoursDEvenementEtLesRepasQueLesReglesRefusent() {
        // Arrange
        SurplusAReemployer surplus = RecommandationFabrique.surplus(saute, DEBUT, DEBUT.plusDays(3));
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(2), new TreeMap<>(Map.of(JOUR2, List.of(saute), JOUR3,
                List.of(saute))));
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus).mets(RecommandationFabrique.mets(saute, plat))
                .surplus(surplus).admission(apres -> false);

        // Act
        Recommandations recommandations = new PolitiqueReemploiSurplus().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.introuvables()).singleElement().extracting(ReemploiIntrouvable::facteurs).asList()
                .contains(new Facteur("joursEvenementEcartes", "1"), new Facteur("repasExamines", "1"));
    }

    @Test
    void doitDireCeQueChaqueStrategieLit() {
        // Arrange
        List<PolitiqueRecommandation> politiques = List.of(new PolitiqueReemploiSurplus(), new PolitiqueIngredientsCommuns(),
                new PolitiqueMetsApprecies());

        // Act
        List<List<Boolean>> lectures = politiques.stream().map(politique -> List.of(politique.exigeSurplus(), politique.exigeHistorique(),
                politique.exigeCandidatsDuBottin())).toList();

        // Assert
        assertThat(lectures).containsExactly(List.of(true, false, false), List.of(false, false, true), List.of(false, true, false));
    }

    // Ingrédients communs (EF-49)

    @Test
    void doitProposerLeCandidatQuiPartageLePlusDeDenrees() {
        // Arrange
        UUID riz = UUID.randomUUID();
        UUID boeuf = UUID.randomUUID();
        UUID poulet = UUID.randomUUID();
        RecetteId riz2 = CompositionFabrique.recette();
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR1, List.of(saute, pouding), JOUR2,
                        List.of(ragout))))
                .mets(RecommandationFabrique.mets(saute, plat, riz, poulet), RecommandationFabrique.mets(ragout, plat, boeuf),
                        RecommandationFabrique.mets(pouding, dessert, riz), RecommandationFabrique.mets(riz2, plat, riz, poulet))
                .candidats(plat, riz2);

        // Act
        Recommandations recommandations = new PolitiqueIngredientsCommuns().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).singleElement().satisfies(proposition -> {
            assertThat(proposition.remplace()).contains(ragout);
            assertThat(proposition.propose()).isEqualTo(riz2);
            assertThat(proposition.gain()).isEqualByComparingTo("1");
            assertThat(proposition.facteurs()).contains(new Facteur("denreesAvant", "3"), new Facteur("denreesApres", "2"),
                    new Facteur("denreesPartagees", "2"));
        });
    }

    @Test
    void doitNeRienProposerSansGainNiCandidatConnuNiAdmission() {
        // Arrange
        UUID riz = UUID.randomUUID();
        RecetteId inconnu = CompositionFabrique.recette();
        RecetteId autre = CompositionFabrique.recette();
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR1, List.of(saute, pouding))))
                .mets(RecommandationFabrique.mets(saute, plat, riz), RecommandationFabrique.nonType(pouding),
                        RecommandationFabrique.mets(autre, plat, UUID.randomUUID()))
                .candidats(plat, saute, inconnu, autre);

        // Act
        Recommandations recommandations = new PolitiqueIngredientsCommuns().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitRefuserLeGainQueLesReglesNAdmettentPas() {
        // Arrange
        UUID riz = UUID.randomUUID();
        RecetteId riz2 = CompositionFabrique.recette();
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(menus(Map.of(JOUR1, List.of(saute, pouding))))
                .mets(RecommandationFabrique.mets(saute, plat, UUID.randomUUID()), RecommandationFabrique.mets(pouding, dessert, riz),
                        RecommandationFabrique.mets(riz2, plat, riz)).candidats(plat, riz2).admission(apres -> false);

        // Act
        Recommandations recommandations = new PolitiqueIngredientsCommuns().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitJugerUnRepasDuCycleUneSeuleFoisSurLHorizon() {
        // Arrange
        UUID riz = UUID.randomUUID();
        RecetteId riz2 = CompositionFabrique.recette();
        RecommandationFabrique.Contexte contexte = RecommandationFabrique.contexte(CompositionFabrique.menus(2, Map.of(JOUR1,
                        List.of(saute, pouding))))
                .mets(RecommandationFabrique.mets(saute, plat, UUID.randomUUID()), RecommandationFabrique.mets(pouding, dessert, riz),
                        RecommandationFabrique.mets(riz2, plat, riz)).candidats(plat, riz2);

        // Act
        Recommandations recommandations = new PolitiqueIngredientsCommuns().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).hasSize(1);
    }

    // Mets appréciés (EF-26)

    @Test
    void doitProposerLeMetsMieuxChoisiAuSiteALaPeriode() {
        // Arrange
        RecommandationFabrique.Contexte contexte = apprecies().historique(services(DEBUT.minusYears(1), 3, 10, 30));

        // Act
        Recommandations recommandations = new PolitiqueMetsApprecies().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).singleElement().satisfies(proposition -> {
            assertThat(proposition.remplace()).contains(saute);
            assertThat(proposition.propose()).isEqualTo(ragout);
            assertThat(proposition.facteurs()).contains(new Facteur("indiceRemplace", "0.50"), new Facteur("indicePropose", "1.50"),
                    new Facteur("servicesPropose", "3"));
        });
    }

    @Test
    void doitNeRienProposerSousLeMinimumDeServicesObserves() {
        // Arrange
        RecommandationFabrique.Contexte contexte = apprecies().historique(services(DEBUT.minusDays(7), 2, 10, 30));

        // Act
        Recommandations recommandations = new PolitiqueMetsApprecies().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitNeRienProposerSousLEcartMinimumDIndice() {
        // Arrange
        RecommandationFabrique.Contexte contexte = apprecies().historique(services(DEBUT.minusDays(7), 3, 19, 21));

        // Act
        Recommandations recommandations = new PolitiqueMetsApprecies().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitIgnorerLesServicesHorsPeriodeDAutresRepasOuSansComparaison() {
        // Arrange
        List<ServiceObserve> observes = new ArrayList<>(services(DEBUT.minusDays(120), 3, 10, 30));
        observes.add(new ServiceObserve(DEBUT.minusDays(1), SOUPER, saute, BigDecimal.TEN));
        observes.add(new ServiceObserve(DEBUT.minusDays(1), SOUPER, ragout, BigDecimal.ONE));
        observes.add(new ServiceObserve(DEBUT.minusDays(2), DINER, saute, BigDecimal.TEN));
        observes.add(new ServiceObserve(DEBUT.minusDays(3), DINER, saute, BigDecimal.ZERO));
        observes.add(new ServiceObserve(DEBUT.minusDays(3), DINER, ragout, BigDecimal.ZERO));
        observes.add(new ServiceObserve(DEBUT.minusDays(3), DINER, pouding, BigDecimal.ONE));
        RecommandationFabrique.Contexte contexte = apprecies().historique(observes);

        // Act
        Recommandations recommandations = new PolitiqueMetsApprecies().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitRefuserLeMetsApprecieQueLesReglesNAdmettentPas() {
        // Arrange
        RecommandationFabrique.Contexte contexte = apprecies().historique(services(DEBUT.minusDays(7), 3, 10, 30)).admission(apres -> false);

        // Act
        Recommandations recommandations = new PolitiqueMetsApprecies().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitEcarterLeCandidatTropPeuObserveOuJamaisServi() {
        // Arrange
        RecetteId autre = CompositionFabrique.recette();
        RecetteId nouveau = CompositionFabrique.recette();
        List<ServiceObserve> observes = new ArrayList<>(services(DEBUT.minusDays(7), 2, 10, 30));
        observes.add(new ServiceObserve(DEBUT.minusDays(1), DINER, saute, BigDecimal.TEN));
        observes.add(new ServiceObserve(DEBUT.minusDays(1), DINER, autre, BigDecimal.TEN));
        observes.add(new ServiceObserve(DEBUT.minusDays(1), DINER, sansType, BigDecimal.TEN));
        RecommandationFabrique.Contexte contexte = apprecies().mets(RecommandationFabrique.mets(autre, plat),
                RecommandationFabrique.mets(nouveau, plat)).candidats(plat, ragout, nouveau).historique(observes);

        // Act
        Recommandations recommandations = new PolitiqueMetsApprecies().recommander(contexte.construire());

        // Assert
        assertThat(recommandations.propositions()).isEmpty();
    }

    @Test
    void doitPublierLaSaisonEtLesEvenementsDeLAnalyse() {
        // Act
        Recommandations recommandations = new PolitiqueMetsApprecies().recommander(apprecies().construire());

        // Assert
        assertThat(recommandations.facteurs()).containsExactly(new Facteur("evenements", "0"), new Facteur("saisonJours", "28"));
    }

    /** Dîner du jour 1 : le sauté et le pouding ; le ragoût est un candidat du même type ; le cycle couvre l'horizon. */
    private RecommandationFabrique.Contexte apprecies() {
        return RecommandationFabrique.contexte(CompositionFabrique.menus(7, Map.of(JOUR1, List.of(saute, pouding))))
                .mets(RecommandationFabrique.mets(saute, plat), RecommandationFabrique.mets(ragout, plat),
                        RecommandationFabrique.mets(pouding, dessert), RecommandationFabrique.nonType(sansType))
                .candidats(plat, saute, ragout);
    }

    /** {@code fois} dîners consécutifs jusqu'à ce jour où le sauté et le ragoût sont offerts ensemble, avec le pouding seul de son type. */
    private List<ServiceObserve> services(LocalDate dernier, int fois, int sautes, int ragouts) {
        List<ServiceObserve> observes = new ArrayList<>();
        for (int rang = 0; rang < fois; rang++) {
            LocalDate jour = dernier.minusDays(rang);
            observes.add(new ServiceObserve(jour, DINER, saute, BigDecimal.valueOf(sautes)));
            observes.add(new ServiceObserve(jour, DINER, ragout, BigDecimal.valueOf(ragouts)));
            observes.add(new ServiceObserve(jour, DINER, pouding, BigDecimal.valueOf(40)));
        }
        return observes;
    }

    private static MenusCycle menus(Map<RepasDuCycle, List<RecetteId>> repas) {
        return CompositionFabrique.menus(7, repas);
    }
}
