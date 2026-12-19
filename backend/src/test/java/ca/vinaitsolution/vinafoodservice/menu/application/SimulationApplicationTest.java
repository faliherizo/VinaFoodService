package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.AppliquerScenarioCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.EnregistrerScenarioCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.AppliquerScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.EnregistrerScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ComparerScenariosRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireScenarioRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerScenariosRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.RecommanderRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ComparerScenariosGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireScenarioGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerScenariosGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.SimulerGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Simulateur;
import ca.vinaitsolution.vinafoodservice.menu.application.service.SourcesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariationsValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ComparaisonVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresenceContingentVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesJourVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioEnregistreVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SimulationVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondScenariosAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioNonAdmis;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioSansChangement;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.SimulationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.SimulateurScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.DecisionsRecommandationMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.PopularitesMenuFixes;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ScenariosMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationSourcesFixes;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.CONTINGENT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DEBUT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER_1;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.DINER_2;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.GRAIN;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.LAIT;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.POULET;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.RIZ;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.SAUTE;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationFabrique.VOLAILLE;
import static ca.vinaitsolution.vinafoodservice.menu.doublure.SimulationSourcesFixes.ingredient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Simulation de scénarios sur doublures (VF-20, EF-28 ; ADR 0151) : lecture des sources publiées, montants réservés à qui lit les
 * coûts, refus typés, scénarios enregistrés recalculés à la lecture, comparaison, application des remplacements par la commande du
 * cycle avec admission des règles.
 *
 * <p>Jeu d'essai de {@code SimulationFabrique} : dîner du jour 1 (poulet, riz) et du jour 2 (poulet), 10 puis 20 présences ; référence
 * de 30 couverts, 26,00 $ et 16,00 $ d'achats.
 */
class SimulationApplicationTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur HORS_PORTEE = permission -> Optional.of(Set.of(UUID.randomUUID()));
    private static final PorteeUtilisateur SANS_COUTS = permission -> CoutsPublies.PERMISSION_LECTURE.equals(permission)
            ? Optional.of(Set.of()) : Optional.empty();
    private static final Acteur CONSEILLERE = new Acteur("conseillere");
    private static final UUID PRINCIPAL = UUID.fromString("00000000-0000-4000-8000-0000000000e1");
    private static final UUID ACCOMPAGNEMENT = UUID.fromString("00000000-0000-4000-8000-0000000000e2");
    private static final RecommanderRequete.Periode DEUX_JOURS = new RecommanderRequete.Periode(Optional.of(DEBUT), Optional.of(2));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = MenuFabrique.site();
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final CycleMenusRepositoryMemoire cycles = new CycleMenusRepositoryMemoire();
    private final SimulationSourcesFixes sources = new SimulationSourcesFixes();
    private final RotationsFixes rotations = new RotationsFixes();
    private final ScenariosMemoire scenarios = new ScenariosMemoire();
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final PopularitesMenuFixes popularites = new PopularitesMenuFixes();

    SimulationApplicationTest() {
        sources.mets(POULET, "Poulet à la crème", ingredient(VOLAILLE, "0.2", "5"));
        sources.mets(RIZ, "Riz", ingredient(GRAIN, "0.1", "2"));
        sources.mets(SAUTE, "Sauté", ingredient(GRAIN, "0.1", "2"), ingredient(LAIT, "0.1", "1"));
        sources.presences(DEBUT, DINER, 10);
        sources.presences(DEBUT.plusDays(1), DINER, 20);
        sources.stock(VOLAILLE, "2");
        sources.observee(POULET, "18", "2");
        sources.observee(RIZ, "9.5", "0.5");
        rotations.presences(new PresencesJourVue(DEBUT, List.of(new PresenceContingentVue(CONTINGENT, "Équipe A", 8))));
    }

    private Simulateur simulateur(PorteeUtilisateur portee) {
        return new Simulateur(new SourcesSimulation(sources, new SourcesSimulation.Previsions(sources, rotations, popularites, bottin),
                new SourcesSimulation.Production(sources, sources), portee), new SimulateurScenario(), horloge);
    }

    private AccesLectureCycle lecture(PorteeUtilisateur portee) {
        return new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), portee);
    }

    private Optional<SimulationVue> simuler(PorteeUtilisateur portee, CycleId cycle, SimulerRequete.Variation... variations) {
        return new SimulerGestionnaire(lecture(portee), simulateur(portee))
                .traiter(new SimulerRequete(locataire, cycle, DEUX_JOURS, List.of(variations)));
    }

    private ScenarioEnregistreVue enregistrer(CycleId cycle, String nom, RecommanderRequete.Periode periode,
                                              SimulerRequete.Variation... variations) {
        return new EnregistrerScenarioGestionnaire(lecture(TOUT_LE_TENANT), simulateur(TOUT_LE_TENANT), scenarios, UUID::randomUUID)
                .traiter(new EnregistrerScenarioCommande(locataire, cycle, new EnregistrerScenarioCommande.Saisie(nom, periode,
                        List.of(variations)), CONSEILLERE));
    }

    private AppliquerScenarioGestionnaire application(Controles controles) {
        return new AppliquerScenarioGestionnaire(new AccesCycle(cycles, TOUT_LE_TENANT), scenarios, controles,
                new AppliquerScenarioGestionnaire.Services(new DecisionsRecommandationMemoire(), horloge));
    }

    private Controles sansRegle() {
        return ApplicationComposition.controles(new RegleCompositionRepositoryMemoire(), new ClassementMetsRepositoryMemoire(), bottin);
    }

    private CycleMenus cycle(EtatCycle etat, Map<RepasDuCycle, List<RecetteId>> repas) {
        CycleMenus cycle = new CycleMenus(new CycleId(UUID.randomUUID()), locataire, MenuFabrique.planification(site, 7, DEBUT.toString()),
                new CycleMenus.Contenu(etat, Map.of(), repas, CycleMenus.Suivi.INITIAL));
        cycles.ajouter(cycle);
        return cycle;
    }

    private CycleMenus cycle(EtatCycle etat) {
        return cycle(etat, Map.of(DINER_1, List.of(POULET, RIZ), DINER_2, List.of(POULET)));
    }

    private static SimulerRequete.Variation presences(String mode, String valeur, UUID contingent) {
        return new SimulerRequete.Variation("presences", null, null,
                new SimulerRequete.Valeur(mode, new BigDecimal(valeur), contingent, null));
    }

    private static SimulerRequete.Variation remplacement(RecetteId remplace, RecetteId propose) {
        return new SimulerRequete.Variation("remplacement", null, new SimulerRequete.Mets(remplace.valeur(), propose.valeur(), null),
                null);
    }

    private static SimulerRequete.Variation prix(UUID denree, String pourcentage) {
        return new SimulerRequete.Variation("prix", null, null, new SimulerRequete.Valeur(null, new BigDecimal(pourcentage), null,
                denree));
    }

    private static SimulerRequete.Variation part(RecetteId mets, String pourcentage) {
        return new SimulerRequete.Variation("part", null, new SimulerRequete.Mets(null, null, mets.valeur()),
                new SimulerRequete.Valeur(null, new BigDecimal(pourcentage), null, null));
    }

    private static SimulationVue.MetsSimule portions(SimulationVue vue, RecetteId mets) {
        return vue.mets().stream().filter(simule -> simule.recetteId().equals(mets.valeur())).findFirst().orElseThrow();
    }

    private static SimulationVue.IndicateurSimule indicateur(SimulationVue vue, String code) {
        return vue.indicateurs().stream().filter(indicateur -> indicateur.code().equals(code)).findFirst().orElseThrow();
    }

    private static List<ErreurChamp> erreurs(Throwable echec) {
        return ((ValidationEchouee) echec).erreurs();
    }

    @Test
    void doitSimulerLaReferenceSurLesSourcesPublieesSansRienEcrire() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(indicateur(vue, "COUVERTS").reference()).isEqualByComparingTo("30");
        assertThat(indicateur(vue, "COUT_TOTAL").scenario()).isEqualByComparingTo("26.00");
        assertThat(indicateur(vue, "ACHATS_VALEUR").ecart()).isEqualByComparingTo("0");
        assertThat(vue.contexte().cycle()).isEqualTo(new SimulationVue.CycleSimule(cycle.id().valeur(), 0, "BROUILLON", true));
        assertThat(vue.contexte().periode()).isEqualTo(new Horizon(DEBUT, 2));
        assertThat(vue.contexte().calculeLe()).isEqualTo(CompositionFabrique.MAINTENANT);
        assertThat(vue.contexte().montantsVisibles()).isTrue();
        assertThat(vue.mets()).extracting(mets -> mets.nom().orElseThrow()).containsExactly("Poulet à la crème", "Riz");
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitPublierLesFacteursDeLaSimulation() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(vue.facteurs()).containsExactly(new Facteur("horizonJours", "2"), new Facteur("repasSimules", "2"),
                new Facteur("repasSansPrevision", "0"), new Facteur("strategiePrevision", "contingents"),
                new Facteur("repartition", "popularite-observee"), new Facteur("repasParPopularite", "0"),
                new Facteur("repasPartsEgales", "2"), new Facteur("datePrix", "2026-12-07"),
                new Facteur("fenetrePertesJours", "56"), new Facteur("tauxPertesSite", "0.0833"),
                new Facteur("metsObservesPertes", "1"), new Facteur("metsInconnus", "0"));
    }

    @Test
    void doitRepartirLesPresencesSelonLaPopulariteObserveeDesTypesDePlat() {
        // Arrange
        bottin.mets(POULET, "Poulet à la crème", PRINCIPAL);
        bottin.mets(RIZ, "Riz", ACCOMPAGNEMENT);
        popularites.fixer(DINER, Map.of(new TypePlatId(PRINCIPAL), new BigDecimal("75"), new TypePlatId(ACCOMPAGNEMENT),
                new BigDecimal("25")));
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(vue.mets()).extracting(SimulationVue.MetsSimule::reference)
                .usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("27.5"), new BigDecimal("2.5"));
        assertThat(vue.facteurs()).contains(new Facteur("repasParPopularite", "1"), new Facteur("repasPartsEgales", "1"));
        assertThat(popularites.lectures()).isEqualTo(1);
        assertThat(popularites.demandes()).singleElement().satisfies(demande -> {
            assertThat(demande.jour()).isEqualTo(DEBUT);
            assertThat(demande.typesPlat()).containsExactlyInAnyOrder(new TypePlatId(PRINCIPAL), new TypePlatId(ACCOMPAGNEMENT));
        });
    }

    @Test
    void doitPartagerLeResteDUnePartFixeeAuProrataDeLaPopularite() {
        // Arrange
        bottin.mets(POULET, "Poulet à la crème", PRINCIPAL);
        bottin.mets(RIZ, "Riz", ACCOMPAGNEMENT);
        bottin.mets(SAUTE, "Sauté", ACCOMPAGNEMENT);
        popularites.fixer(DINER, Map.of(new TypePlatId(PRINCIPAL), new BigDecimal("60"), new TypePlatId(ACCOMPAGNEMENT),
                new BigDecimal("40")));
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, Map.of(DINER_1, List.of(POULET, RIZ, SAUTE)));

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id(), part(SAUTE, "60")).orElseThrow();

        // Assert
        assertThat(portions(vue, RIZ).reference()).isEqualByComparingTo("2");
        assertThat(portions(vue, POULET).scenario()).isEqualByComparingTo("3");
        assertThat(portions(vue, RIZ).scenario()).isEqualByComparingTo("1");
        assertThat(portions(vue, SAUTE).scenario()).isEqualByComparingTo("6");
    }

    @Test
    void doitLireUneFoisLaPopulariteDUneConfigurationQuUnRemplacementCree() {
        // Arrange
        bottin.mets(POULET, "Poulet à la crème", PRINCIPAL);
        bottin.mets(RIZ, "Riz", ACCOMPAGNEMENT);
        bottin.mets(SAUTE, "Sauté", PRINCIPAL);
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id(), remplacement(RIZ, SAUTE)).orElseThrow();

        // Assert
        assertThat(popularites.lectures()).isEqualTo(1);
        assertThat(popularites.demandes()).hasSize(1);
        assertThat(vue.facteurs()).contains(new Facteur("repasParPopularite", "0"), new Facteur("repasPartsEgales", "2"));
    }

    @Test
    void doitRefuserUneSimulationDePlusDeCinqCentsConfigurationsAEstimer() {
        // Arrange
        bottin.mets(POULET, "Poulet à la crème", PRINCIPAL);
        bottin.mets(RIZ, "Riz", ACCOMPAGNEMENT);
        Map<RepasDuCycle, List<RecetteId>> repas = new HashMap<>();
        IntStream.range(0, 251).mapToObj(rang -> new TypeRepasId(UUID.randomUUID())).forEach(type -> IntStream.rangeClosed(1, 2)
                .forEach(jour -> repas.put(new RepasDuCycle(jour, type), List.of(POULET, RIZ))));
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, repas);

        // Act
        Throwable erreur = catchThrowable(() -> simuler(TOUT_LE_TENANT, cycle.id()));

        // Assert
        assertThat(erreur).isInstanceOf(SimulationTropVaste.class);
        assertThat(popularites.lectures()).isZero();
    }

    @Test
    void doitPublierLesContingentsPresentsSurLaPeriode() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(vue.contingents()).containsExactly(new SimulationVue.ContingentSimule(CONTINGENT, "Équipe A"));
    }

    @Test
    void doitLireLaProductionObserveeSurLesCinquanteSixJoursAvantLaPeriode() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        simuler(TOUT_LE_TENANT, cycle.id());

        // Assert
        assertThat(sources.fenetre()).containsExactly(DEBUT.minusDays(56), DEBUT.minusDays(1));
    }

    @Test
    void doitTenirCompteDesContingentsPresentsLusAuxCedules() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id(), presences("POURCENTAGE", "50", CONTINGENT)).orElseThrow();

        // Assert
        assertThat(indicateur(vue, "COUVERTS").scenario()).isEqualByComparingTo("34");
        assertThat(vue.variations()).singleElement().extracting(SimulationVue.VariationSimulee::repasTouches).isEqualTo(1);
    }

    @Test
    void doitSimulerLeRemplacementDUnMetsParUnMetsProposeChiffre() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id(), remplacement(POULET, SAUTE)).orElseThrow();

        // Assert
        assertThat(indicateur(vue, "COUT_TOTAL").scenario()).isEqualByComparingTo("8.50");
        assertThat(vue.mets()).extracting(mets -> mets.nom().orElseThrow()).containsExactly("Poulet à la crème", "Riz", "Sauté");
        assertThat(vue.denrees()).extracting(denree -> denree.denreeId()).containsExactlyInAnyOrder(VOLAILLE, GRAIN, LAIT);
    }

    @Test
    void doitRetirerLesMontantsAQuiNePeutLireLesCoutsDuSite() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        SimulationVue vue = simuler(SANS_COUTS, cycle.id()).orElseThrow();

        // Assert
        assertThat(vue.contexte().montantsVisibles()).isFalse();
        assertThat(vue.indicateurs()).extracting(SimulationVue.IndicateurSimule::code)
                .containsExactly("COUVERTS", "PORTIONS", "PERTES_PORTIONS");
    }

    @Test
    void doitRefuserDeFaireVarierUnPrixSansPermissionDeLireLesCouts() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act & Assert
        assertThatThrownBy(() -> simuler(SANS_COUTS, cycle.id(), presences("ABSOLU", "5", null), prix(VOLAILLE, "10")))
                .isInstanceOf(ValidationEchouee.class)
                .satisfies(echec -> assertThat(erreurs(echec)).containsExactly(
                        new ErreurChamp("variations[1].nature", Simulateur.PRIX_SANS_COUT)));
    }

    @Test
    void doitRefuserUnMetsProposeInconnuDuBottin() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        RecetteId inconnu = new RecetteId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> simuler(TOUT_LE_TENANT, cycle.id(), prix(VOLAILLE, "10"), remplacement(POULET, inconnu)))
                .isInstanceOf(ValidationEchouee.class)
                .satisfies(echec -> assertThat(erreurs(echec)).containsExactly(
                        new ErreurChamp("variations[1].proposeId", Simulateur.METS_INCONNU)));
    }

    @Test
    void doitNommerChaqueVariationInvalideParSonRang() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act & Assert
        assertThatThrownBy(() -> simuler(TOUT_LE_TENANT, cycle.id(), presences("ABSOLU", "5", null),
                new SimulerRequete.Variation("meteo", null, null, null)))
                .isInstanceOf(ValidationEchouee.class)
                .satisfies(echec -> assertThat(erreurs(echec)).containsExactly(
                        new ErreurChamp("variations[1].nature", VariationsValidation.NATURE_INCONNUE)));
    }

    @Test
    void doitCompterLesMetsDuCycleQueLeCoutNeConnaitPas() {
        // Arrange
        RecetteId inconnu = new RecetteId(UUID.randomUUID());
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, Map.of(DINER_1, List.of(POULET, inconnu)));

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(vue.facteurs()).contains(new Facteur("metsInconnus", "1"), new Facteur("repasSimules", "1"));
        assertThat(vue.mets()).extracting(SimulationVue.MetsSimule::nom).contains(Optional.empty());
    }

    @Test
    void doitClasserLesMetsSansNomParIdentifiant() {
        // Arrange
        RecetteId premier = new RecetteId(UUID.fromString("00000000-0000-4000-8000-00000000f001"));
        RecetteId second = new RecetteId(UUID.fromString("00000000-0000-4000-8000-00000000f002"));
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, Map.of(DINER_1, List.of(second, premier)));

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(vue.mets()).extracting(SimulationVue.MetsSimule::recetteId).containsExactly(premier.valeur(), second.valeur());
    }

    @Test
    void doitPublierLesParametresDeChaqueNatureDeVariation() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        SimulerRequete.Variation remplacementDuDiner = new SimulerRequete.Variation("remplacement",
                new SimulerRequete.Repas(DINER_1.jour(), DINER_1.typeRepas().valeur()),
                new SimulerRequete.Mets(RIZ.valeur(), SAUTE.valeur(), null), null);
        SimulerRequete.Variation part = new SimulerRequete.Variation("part", null, new SimulerRequete.Mets(null, null, POULET.valeur()),
                new SimulerRequete.Valeur(null, new BigDecimal("40"), null, null));

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id(), remplacementDuDiner, prix(GRAIN, "10"), part).orElseThrow();

        // Assert
        assertThat(vue.variations()).extracting(SimulationVue.VariationSimulee::nature, SimulationVue.VariationSimulee::parametres)
                .containsExactly(
                        tuple("remplacement", new SimulationVue.ParametresVariation(Optional.of(1), Optional.of(DINER.valeur()),
                                Optional.of(RIZ.valeur()), Optional.of(SAUTE.valeur()), Optional.empty(), Optional.empty(),
                                Optional.empty(), Optional.empty(), Optional.empty())),
                        tuple("prix", new SimulationVue.ParametresVariation(Optional.empty(), Optional.empty(), Optional.empty(),
                                Optional.empty(), Optional.empty(), Optional.of(new BigDecimal("10")), Optional.empty(),
                                Optional.of(GRAIN), Optional.empty())),
                        tuple("part", new SimulationVue.ParametresVariation(Optional.empty(), Optional.empty(), Optional.empty(),
                                Optional.empty(), Optional.empty(), Optional.of(new BigDecimal("40")), Optional.empty(),
                                Optional.empty(), Optional.of(POULET.valeur()))));
    }

    @Test
    void doitSimulerSansLireLeCoutNiLeStockQuandLaPeriodeNaAucunMets() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, Map.of());

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(sources.lecturesDeChiffrage()).isZero();
        assertThat(vue.denrees()).isEmpty();
        assertThat(indicateur(vue, "COUVERTS").reference()).isEqualByComparingTo("0");
    }

    @Test
    void doitCompterLesRepasSansPrevision() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, Map.of(DINER_1, List.of(POULET), new RepasDuCycle(2, new TypeRepasId(UUID.randomUUID())),
                List.of(RIZ)));

        // Act
        SimulationVue vue = simuler(TOUT_LE_TENANT, cycle.id()).orElseThrow();

        // Assert
        assertThat(vue.facteurs()).contains(new Facteur("repasSansPrevision", "1"));
    }

    @Test
    void doitRefuserUneSimulationDePlusDeCinqCentsMets() {
        // Arrange
        Map<RepasDuCycle, List<RecetteId>> repas = new HashMap<>();
        List<TypeRepasId> types = IntStream.range(0, 32).mapToObj(rang -> new TypeRepasId(UUID.randomUUID())).toList();
        IntStream.rangeClosed(1, 2).forEach(jour -> types.forEach(type -> repas.put(new RepasDuCycle(jour, type),
                IntStream.range(0, 8).mapToObj(rang -> new RecetteId(UUID.randomUUID())).toList())));
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, repas);

        // Act & Assert
        assertThatThrownBy(() -> simuler(TOUT_LE_TENANT, cycle.id())).isInstanceOf(SimulationTropVaste.class);
    }

    @Test
    void doitTaireUnCycleHorsDeLaPortee() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        Optional<SimulationVue> vue = simuler(HORS_PORTEE, cycle.id());

        // Assert
        assertThat(vue).isEmpty();
    }

    @Test
    void doitEnregistrerLaDefinitionDuScenarioAvecSonAuteurEtSonInstant() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        ScenarioEnregistreVue enregistre = enregistrer(cycle.id(), "  Arrivée d'une équipe  ", DEUX_JOURS, presences("ABSOLU", "10", null));

        // Assert
        ScenarioSimulation lu = scenarios.charger(locataire, cycle.id(), new ScenarioId(enregistre.id())).orElseThrow();
        assertThat(lu.definition().nom()).isEqualTo(new NomScenario("Arrivée d'une équipe"));
        assertThat(lu.definition().periode()).isEqualTo(new Horizon(DEBUT, 2));
        assertThat(lu.definition().variations().liste()).hasSize(1);
        assertThat(lu.creation()).isEqualTo(new Acte(CONSEILLERE, CompositionFabrique.MAINTENANT));
    }

    @Test
    void doitRefuserUnScenarioQuiNeSeSimulePas() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        Throwable echec = catchThrowable(() -> enregistrer(cycle.id(), "Inconnu", DEUX_JOURS,
                remplacement(POULET, new RecetteId(UUID.randomUUID()))));

        // Assert
        assertThat(echec).isInstanceOf(ValidationEchouee.class);
        assertThat(scenarios.compter(locataire, cycle.id())).isZero();
    }

    @Test
    void doitRefuserUnNomDeScenarioVide() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act & Assert
        assertThatThrownBy(() -> enregistrer(cycle.id(), " ", DEUX_JOURS)).isInstanceOf(ValidationEchouee.class)
                .satisfies(echec -> assertThat(erreurs(echec)).extracting(ErreurChamp::code).containsExactly(NomScenario.INVALIDE));
    }

    @Test
    void doitRefuserDEnregistrerSurUnCycleHorsDeLaPortee() {
        // Arrange
        CycleId inconnu = new CycleId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> enregistrer(inconnu, "Ailleurs", DEUX_JOURS)).isInstanceOf(CycleIntrouvable.class);
    }

    @Test
    void doitRefuserLeCinquanteEtUniemeScenarioDuCycle() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        IntStream.range(0, ScenarioSimulation.PLAFOND_PAR_CYCLE).forEach(rang -> enregistrer(cycle.id(), "Scénario " + rang, DEUX_JOURS));

        // Act & Assert
        assertThatThrownBy(() -> enregistrer(cycle.id(), "De trop", DEUX_JOURS)).isInstanceOf(PlafondScenariosAtteint.class);
    }

    @Test
    void doitListerLesScenariosDuCycleDuPlusRecentAuPlusAncien() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        enregistrer(cycle.id(), "Premier", DEUX_JOURS);
        horloge.avancer(Duration.ofMinutes(5));
        enregistrer(cycle.id(), "Second", DEUX_JOURS, presences("ABSOLU", "10", null));

        // Act
        Page<ScenarioResumeVue> page = new ListerScenariosGestionnaire(lecture(TOUT_LE_TENANT), scenarios)
                .traiter(new ListerScenariosRequete(locataire, cycle.id(), new Pagination(1, 20))).orElseThrow();

        // Assert
        assertThat(page.elements()).extracting(ScenarioResumeVue::nom, ScenarioResumeVue::variations, ScenarioResumeVue::creePar)
                .containsExactly(tuple("Second", 1, "conseillere"),
                        tuple("Premier", 0, "conseillere"));
        assertThat(page.total()).isEqualTo(2);
    }

    @Test
    void doitTaireLaListeDesScenariosDUnCycleHorsDeLaPortee() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);

        // Act
        Optional<Page<ScenarioResumeVue>> page = new ListerScenariosGestionnaire(lecture(HORS_PORTEE), scenarios)
                .traiter(new ListerScenariosRequete(locataire, cycle.id(), new Pagination(1, 20)));

        // Assert
        assertThat(page).isEmpty();
    }

    @Test
    void doitRecalculerUnScenarioEnregistreSurLesDonneesDuMoment() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        UUID id = enregistrer(cycle.id(), "Arrivée", DEUX_JOURS, presences("ABSOLU", "10", null)).id();
        sources.presences(DEBUT, DINER, 20);
        horloge.avancer(Duration.ofHours(1));

        // Act
        SimulationVue vue = new LireScenarioGestionnaire(lecture(TOUT_LE_TENANT), scenarios, simulateur(TOUT_LE_TENANT))
                .traiter(new LireScenarioRequete(locataire, cycle.id(), new ScenarioId(id))).orElseThrow();

        // Assert
        assertThat(indicateur(vue, "COUVERTS").reference()).isEqualByComparingTo("40");
        assertThat(indicateur(vue, "COUVERTS").scenario()).isEqualByComparingTo("60");
        assertThat(vue.contexte().calculeLe()).isEqualTo(CompositionFabrique.MAINTENANT.plus(Duration.ofHours(1)));
        assertThat(vue.contexte().scenario()).get().extracting(ScenarioResumeVue::nom).isEqualTo("Arrivée");
    }

    @Test
    void doitSignalerUnScenarioInconnuDuCycle() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        LireScenarioGestionnaire gestionnaire = new LireScenarioGestionnaire(lecture(TOUT_LE_TENANT), scenarios, simulateur(TOUT_LE_TENANT));
        LireScenarioRequete requete = new LireScenarioRequete(locataire, cycle.id(), new ScenarioId(UUID.randomUUID()));

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(requete)).isInstanceOf(ScenarioIntrouvable.class);
    }

    @Test
    void doitComparerDeuxScenariosDeLaMemePeriode() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        ScenarioId premier = new ScenarioId(enregistrer(cycle.id(), "Arrivée", DEUX_JOURS, presences("ABSOLU", "10", null)).id());
        ScenarioId second = new ScenarioId(enregistrer(cycle.id(), "Sauté", DEUX_JOURS, remplacement(POULET, SAUTE)).id());

        // Act
        ComparaisonVue comparaison = new ComparerScenariosGestionnaire(lecture(TOUT_LE_TENANT), scenarios, simulateur(TOUT_LE_TENANT))
                .traiter(new ComparerScenariosRequete(locataire, cycle.id(), List.of(second, premier))).orElseThrow();

        // Assert
        assertThat(comparaison.simulations()).extracting(vue -> vue.contexte().scenario().orElseThrow().nom())
                .containsExactly("Sauté", "Arrivée");
        assertThat(comparaison.simulations()).extracting(vue -> indicateur(vue, "COUT_TOTAL").scenario())
                .usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("8.50"), new BigDecimal("42.00"));
    }

    @Test
    void doitRefuserDeComparerDesScenariosDePeriodesDifferentes() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        ScenarioId premier = new ScenarioId(enregistrer(cycle.id(), "Deux jours", DEUX_JOURS).id());
        ScenarioId second = new ScenarioId(enregistrer(cycle.id(), "Une semaine",
                new RecommanderRequete.Periode(Optional.of(DEBUT), Optional.of(7))).id());
        ComparerScenariosGestionnaire gestionnaire = new ComparerScenariosGestionnaire(lecture(TOUT_LE_TENANT), scenarios,
                simulateur(TOUT_LE_TENANT));
        ComparerScenariosRequete requete = new ComparerScenariosRequete(locataire, cycle.id(), List.of(premier, second));

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(requete)).isInstanceOf(ValidationEchouee.class)
                .satisfies(echec -> assertThat(erreurs(echec)).containsExactly(
                        new ErreurChamp("ids", ComparerScenariosGestionnaire.PERIODES_DIFFERENTES)));
    }

    @Test
    void doitRefuserDeComparerUnScenarioInconnu() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        ScenarioId connu = new ScenarioId(enregistrer(cycle.id(), "Connu", DEUX_JOURS).id());
        ComparerScenariosGestionnaire gestionnaire = new ComparerScenariosGestionnaire(lecture(TOUT_LE_TENANT), scenarios,
                simulateur(TOUT_LE_TENANT));
        ComparerScenariosRequete requete = new ComparerScenariosRequete(locataire, cycle.id(),
                List.of(connu, new ScenarioId(UUID.randomUUID())));

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(requete)).isInstanceOf(ScenarioIntrouvable.class);
    }

    @Test
    void doitExigerDeDeuxATroisScenariosDistinctsAComparer() {
        // Arrange
        ScenarioId seul = new ScenarioId(UUID.randomUUID());
        List<List<ScenarioId>> invalides = List.of(List.of(seul), List.of(seul, seul),
                IntStream.range(0, 4).mapToObj(rang -> new ScenarioId(UUID.randomUUID())).toList());
        List<String> codes = new ArrayList<>();

        // Act
        invalides.forEach(ids -> codes.add(rejet(ids)));

        // Assert
        assertThat(codes).containsOnly(ComparerScenariosRequete.NOMBRE_INVALIDE).hasSize(3);
    }

    private String rejet(List<ScenarioId> ids) {
        try {
            new ComparerScenariosRequete(locataire, new CycleId(UUID.randomUUID()), ids);
            return "admis";
        } catch (ValidationEchouee echec) {
            return echec.erreurs().getFirst().code();
        }
    }

    @Test
    void doitAppliquerLesRemplacementsAuCycleParSaCommandeDeComposition() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        ScenarioId scenario = new ScenarioId(enregistrer(cycle.id(), "Sauté", DEUX_JOURS, remplacement(POULET, SAUTE),
                presences("ABSOLU", "10", null)).id());

        // Act
        VersionEnregistreeVue version = application(sansRegle()).traiter(new AppliquerScenarioCommande(locataire, cycle.id(), scenario,
                VersionAgregat.INITIALE, CONSEILLERE));

        // Assert
        CycleMenus applique = cycles.charger(locataire, cycle.id()).orElseThrow();
        assertThat(version.version()).isEqualTo(2);
        assertThat(applique.repas()).containsEntry(DINER_1, List.of(SAUTE, RIZ)).containsEntry(DINER_2, List.of(SAUTE));
        assertThat(cycles.modifications(locataire, cycle.id(), new Pagination(1, 20)).elements())
                .extracting(modification -> modification.motif().orElseThrow(), modification -> modification.auteur())
                .containsOnly(tuple("Sauté", "conseillere"));
    }

    @Test
    void doitRefuserDAppliquerSurUneVersionPerimee() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        ScenarioId scenario = new ScenarioId(enregistrer(cycle.id(), "Sauté", DEUX_JOURS, remplacement(POULET, SAUTE)).id());
        AppliquerScenarioCommande commande = new AppliquerScenarioCommande(locataire, cycle.id(), scenario, new VersionAgregat(3),
                CONSEILLERE);

        // Act & Assert
        assertThatThrownBy(() -> application(sansRegle()).traiter(commande)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitRefuserDAppliquerAUnCycleApprouve() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.APPROUVE);
        ScenarioSimulation scenario = new ScenarioSimulation(new ScenarioId(UUID.randomUUID()), locataire,
                new ScenarioSimulation.Definition(cycle.id(), new NomScenario("Sauté"), new Horizon(DEBUT, 2), Variations.AUCUNE),
                new Acte(CONSEILLERE, CompositionFabrique.MAINTENANT));
        scenarios.ajouter(scenario);
        AppliquerScenarioCommande commande = new AppliquerScenarioCommande(locataire, cycle.id(), scenario.id(), VersionAgregat.INITIALE,
                CONSEILLERE);

        // Act & Assert
        assertThatThrownBy(() -> application(sansRegle()).traiter(commande)).isInstanceOf(CycleNonModifiable.class);
    }

    @Test
    void doitRefuserDAppliquerUnScenarioSansRemplacementQuiChange() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        ScenarioId scenario = new ScenarioId(enregistrer(cycle.id(), "Présences", DEUX_JOURS, presences("ABSOLU", "10", null)).id());
        AppliquerScenarioCommande commande = new AppliquerScenarioCommande(locataire, cycle.id(), scenario, VersionAgregat.INITIALE,
                CONSEILLERE);

        // Act & Assert
        assertThatThrownBy(() -> application(sansRegle()).traiter(commande)).isInstanceOf(ScenarioSansChangement.class);
    }

    @Test
    void doitRefuserDAppliquerUnScenarioInconnu() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON);
        AppliquerScenarioCommande commande = new AppliquerScenarioCommande(locataire, cycle.id(), new ScenarioId(UUID.randomUUID()),
                VersionAgregat.INITIALE, CONSEILLERE);

        // Act & Assert
        assertThatThrownBy(() -> application(sansRegle()).traiter(commande)).isInstanceOf(ScenarioIntrouvable.class);
    }

    @Test
    void doitRefuserDAppliquerUnScenarioQueLesReglesBloquantesNAdmettentPas() {
        // Arrange
        ApplicationComposition.Bloquante bloquante = ApplicationComposition.bloquante(locataire, bottin);
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, Map.of(DINER_1, List.of(bloquante.premier(), RIZ)));
        ScenarioSimulation scenario = new ScenarioSimulation(new ScenarioId(UUID.randomUUID()), locataire,
                new ScenarioSimulation.Definition(cycle.id(), new NomScenario("Volaille"), new Horizon(DEBUT, 2), new Variations(List.of(
                        new RemplacementMets(Optional.empty(), RIZ, bloquante.second())))),
                new Acte(CONSEILLERE, CompositionFabrique.MAINTENANT));
        scenarios.ajouter(scenario);
        AppliquerScenarioCommande commande = new AppliquerScenarioCommande(locataire, cycle.id(), scenario.id(), VersionAgregat.INITIALE,
                CONSEILLERE);

        // Act
        Throwable echec = catchThrowable(() -> application(bloquante.controles()).traiter(commande));

        // Assert
        assertThat(echec).isInstanceOf(ScenarioNonAdmis.class);
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().repas()).containsEntry(DINER_1, List.of(bloquante.premier(), RIZ));
    }
}
