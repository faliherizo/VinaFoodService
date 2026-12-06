package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderRecommandationCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderRecommandationGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerDecisionsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.RecommanderRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ReemploisSiteRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerDecisionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.RecommanderGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ReemploisSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Recommandeur;
import ca.vinaitsolution.vinafoodservice.menu.application.service.SourcesRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RecommandationsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReemploisVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.RecommandationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueIngredientsCommuns;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueMetsApprecies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueReemploiSurplus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreRecommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.DecisionsRecommandationMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SourcesRecommandationFixes;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Recommandations de menus sur doublures (VF-19 ; EF-26, EF-48, EF-49 ; ADR 0143) : lecture expliquée, décision recalculée sur la
 * version lue, acceptation par la commande du cycle, refus motivé, réemploi des surplus au registre.
 *
 * <p>Cycle de 7 jours commencé le 2 novembre 2026 : au dîner du jour 1, le sauté (riz, poulet) et le pouding (riz) ; au dîner du jour 2,
 * le ragoût (bœuf). Le bottin offre aussi un riz au poulet (riz, poulet) du type des plats.
 */
class RecommandationApplicationTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur HORS_PORTEE = permission -> Optional.of(Set.of(UUID.randomUUID()));
    private static final PorteeUtilisateur SANS_COUTS = permission -> CoutsPublies.PERMISSION_LECTURE.equals(permission)
            ? Optional.of(Set.of()) : Optional.empty();
    private static final LocalDate DEBUT = LocalDate.parse("2026-11-02");
    private static final Acteur CONSEILLERE = new Acteur("conseillere");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = MenuFabrique.site();
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final CycleMenusRepositoryMemoire cycles = new CycleMenusRepositoryMemoire();
    private final RegleCompositionRepositoryMemoire regles = new RegleCompositionRepositoryMemoire();
    private final ClassementMetsRepositoryMemoire classements = new ClassementMetsRepositoryMemoire();
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final SourcesRecommandationFixes sources = new SourcesRecommandationFixes();
    private final DecisionsRecommandationMemoire decisions = new DecisionsRecommandationMemoire();
    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final UUID plat = UUID.randomUUID();
    private final UUID dessert = UUID.randomUUID();
    private final UUID riz = UUID.randomUUID();
    private final UUID poulet = UUID.randomUUID();
    private final RecetteId saute = sources.mets("Sauté", plat, riz, poulet);
    private final RecetteId pouding = sources.mets("Pouding", dessert, riz);
    private final RecetteId ragout = sources.mets("Ragoût", plat, UUID.randomUUID());
    private final RecetteId rizPoulet = sources.mets("Riz au poulet", plat, riz, poulet);
    private final RecetteId salade = sources.mets("Salade de poulet", null);

    private Recommandeur recommandeur(PorteeUtilisateur portee) {
        return new Recommandeur(new RegistreRecommandations(List.of(new PolitiqueIngredientsCommuns(), new PolitiqueMetsApprecies(),
                new PolitiqueReemploiSurplus())), new SourcesRecommandation(sources, new SourcesRecommandation.Production(sources, sources),
                ApplicationComposition.controles(regles, classements, bottin), new SourcesRecommandation.Chiffrage(bottin, portee)), decisions);
    }

    private RecommanderGestionnaire lecture(PorteeUtilisateur portee) {
        return new RecommanderGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), portee), recommandeur(portee), horloge);
    }

    private DeciderRecommandationGestionnaire decision() {
        return new DeciderRecommandationGestionnaire(new AccesCycle(cycles, TOUT_LE_TENANT), recommandeur(TOUT_LE_TENANT),
                new DeciderRecommandationGestionnaire.Services(decisions, decisions, UUID::randomUUID, horloge));
    }

    private ReemploisSiteGestionnaire reemplois(PorteeUtilisateur portee) {
        return new ReemploisSiteGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), portee), recommandeur(portee));
    }

    private CycleMenus cycle(EtatCycle etat, String debut) {
        CycleMenus cycle = new CycleMenus(new CycleId(UUID.randomUUID()), locataire, MenuFabrique.planification(site, 7, debut),
                new CycleMenus.Contenu(etat, Map.of(), Map.of(new RepasDuCycle(1, diner), List.of(saute, pouding),
                        new RepasDuCycle(2, diner), List.of(ragout, salade)), CycleMenus.Suivi.INITIAL));
        cycles.ajouter(cycle);
        return cycle;
    }

    private Optional<RecommandationsVue> lire(PorteeUtilisateur portee, CycleId cycle, Optional<String> strategie) {
        return lecture(portee).traiter(new RecommanderRequete(locataire, cycle, strategie,
                new RecommanderRequete.Periode(Optional.of(DEBUT), Optional.of(7))));
    }

    /** Proposition qui remplace ce mets (à gain égal, le candidat retenu dépend de l'ordre des clés). */
    private static Proposition remplacement(RecommandationsVue vue, RecetteId remplace) {
        return vue.recommandations().propositions().stream().filter(proposition -> proposition.remplace().equals(Optional.of(remplace)))
                .findFirst().orElseThrow();
    }

    private DeciderRecommandationCommande commande(CycleId cycle, Proposition proposition, String verdict, Optional<String> motif) {
        return new DeciderRecommandationCommande(locataire, cycle, new DeciderRecommandationCommande.Choix(
                proposition.strategie().valeur(), proposition.cle(), verdict, Optional.of(DEBUT), Optional.of(7)), motif,
                VersionAgregat.INITIALE, CONSEILLERE);
    }

    @Test
    void doitRecommanderParDefautLesIngredientsCommunsExpliquesEtNommes() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");

        // Act
        RecommandationsVue vue = lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow();

        // Assert
        assertThat(vue.strategie()).isEqualTo("ingredients-communs");
        assertThat(vue.strategies()).containsExactly("ingredients-communs", "mets-apprecies", "reemploi-surplus");
        assertThat(vue.cycle()).isEqualTo(new RecommandationsVue.Cycle(cycle.id().valeur(), 0, "BROUILLON", true));
        assertThat(remplacement(vue, ragout).facteurs()).contains(new Facteur("denreesPartagees", "2"));
        assertThat(vue.nom(remplacement(vue, ragout).propose())).get().isIn("Riz au poulet", "Sauté");
        assertThat(vue.facteurs()).containsExactly(new Facteur("horizonJours", "7"), new Facteur("reglesBloquantes", "0"),
                new Facteur("candidatsParType", "20"));
        assertThat(sources.lecturesDeSurplus() + sources.lecturesDeServices()).isZero();
    }

    @Test
    void doitAjouterLeCoutParPortionDesMetsEnCauseQuandLaPersonneLePeutLire() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        bottin.cout(ragout, "4.10", false, Optional.empty());
        bottin.cout(rizPoulet, "2.95", false, Optional.empty());
        bottin.cout(saute, "2.95", false, Optional.empty());

        // Act
        RecommandationsVue vue = lire(TOUT_LE_TENANT, cycle.id(), Optional.of("ingredients-communs")).orElseThrow();

        // Assert
        assertThat(remplacement(vue, ragout).facteurs()).contains(new Facteur("coutRemplace", "4.10"),
                new Facteur("coutPropose", "2.95"));
    }

    @Test
    void doitTaireLeCoutSansPermissionDeLireLesCouts() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        bottin.cout(ragout, "4.10", false, Optional.empty());

        // Act
        RecommandationsVue vue = lire(SANS_COUTS, cycle.id(), Optional.empty()).orElseThrow();

        // Assert
        assertThat(bottin.lecturesDeCouts()).isZero();
        assertThat(remplacement(vue, ragout).facteurs()).extracting(Facteur::code).doesNotContain("coutRemplace");
    }

    @Test
    void doitTaireLeCoutHorsDeLaPorteeDeLecture() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        PorteeUtilisateur coutsAilleurs = permission -> CoutsPublies.PERMISSION_LECTURE.equals(permission)
                ? Optional.of(Set.of(UUID.randomUUID())) : Optional.empty();

        // Act
        lire(coutsAilleurs, cycle.id(), Optional.empty());

        // Assert
        assertThat(bottin.lecturesDeCouts()).isZero();
    }

    @Test
    void doitRefuserUneStrategieQueLeLogicielNOffrePas() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");

        // Act & Assert
        assertThatThrownBy(() -> lire(TOUT_LE_TENANT, cycle.id(), Optional.of("au-hasard"))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitTaireUnCycleHorsDeLaPortee() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");

        // Act
        Optional<RecommandationsVue> vue = lire(HORS_PORTEE, cycle.id(), Optional.empty());

        // Assert
        assertThat(vue).isEmpty();
    }

    @Test
    void doitLireLHistoriqueDuSiteSeulementPourLesMetsApprecies() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.APPROUVE, "2026-11-02");
        IntStream.rangeClosed(1, 3).forEach(rang -> {
            sources.servi(site, new ServiceObserve(DEBUT.minusDays(rang), diner, saute, BigDecimal.TEN));
            sources.servi(site, new ServiceObserve(DEBUT.minusDays(rang), diner, rizPoulet, BigDecimal.valueOf(30)));
        });

        // Act
        RecommandationsVue vue = lire(TOUT_LE_TENANT, cycle.id(), Optional.of("mets-apprecies")).orElseThrow();

        // Assert
        assertThat(vue.cycle().modifiable()).isFalse();
        assertThat(vue.recommandations().propositions()).extracting(Proposition::remplace, Proposition::propose)
                .containsExactly(tuple(Optional.of(saute), rizPoulet));
        assertThat(sources.lecturesDeServices()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnHistoriqueAuDelaDesMetsConnus() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        IntStream.range(0, Recommandeur.METS_MAX).forEach(rang -> sources.servi(site, new ServiceObserve(DEBUT.minusDays(1), diner,
                new RecetteId(UUID.randomUUID()), BigDecimal.ONE)));

        // Act & Assert
        assertThatThrownBy(() -> lire(TOUT_LE_TENANT, cycle.id(), Optional.of("mets-apprecies")))
                .isInstanceOf(RecommandationTropVaste.class);
    }

    @Test
    void doitRefuserDesCandidatsDeTropDeTypesDePlat() {
        // Arrange
        List<RecetteId> varies = IntStream.rangeClosed(0, Recommandeur.TYPES_MAX).mapToObj(rang -> sources.mets("Mets " + rang,
                UUID.randomUUID())).toList();
        CycleMenus cycle = new CycleMenus(new CycleId(UUID.randomUUID()), locataire, MenuFabrique.planification(site, 7, "2026-11-02"),
                new CycleMenus.Contenu(EtatCycle.BROUILLON, Map.of(), Map.of(new RepasDuCycle(1, diner), varies.subList(0, 8),
                        new RepasDuCycle(2, diner), varies.subList(8, 16), new RepasDuCycle(3, diner), varies.subList(16, 24),
                        new RepasDuCycle(4, diner), varies.subList(24, 26)), CycleMenus.Suivi.INITIAL));
        cycles.ajouter(cycle);

        // Act & Assert
        assertThatThrownBy(() -> lire(TOUT_LE_TENANT, cycle.id(), Optional.empty())).isInstanceOf(RecommandationTropVaste.class);
    }

    @Test
    void doitEcarterLeCandidatQuiAjouteUneViolationBloquante() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        FamilleId volaille = CompositionFabrique.famille();
        regles.ajouter(ApplicationComposition.regle(locataire, "non-redondance", CompositionFabrique.familles(Set.of(volaille)),
                Severite.BLOQUANTE));
        classements.enregistrer(ApplicationComposition.classe(locataire, saute, Set.of(volaille)), VersionAgregat.INITIALE);
        classements.enregistrer(ApplicationComposition.classe(locataire, rizPoulet, Set.of(volaille)), VersionAgregat.INITIALE);
        classements.enregistrer(ApplicationComposition.classe(locataire, salade, Set.of(volaille)), VersionAgregat.INITIALE);

        // Act
        RecommandationsVue vue = lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow();

        // Assert
        assertThat(vue.recommandations().propositions()).noneMatch(proposition -> proposition.remplace().equals(Optional.of(ragout)));
        assertThat(vue.facteurs()).contains(new Facteur("reglesBloquantes", "1"));
    }

    @Test
    void doitAccepterUnRemplacementParLaCommandeDuCycleEtLEnregistrer() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);

        // Act
        DecisionEnregistreeVue enregistree = decision().traiter(commande(cycle.id(), proposition, "ACCEPTEE", Optional.empty()));

        // Assert
        assertThat(enregistree.version()).isEqualTo(1);
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().repas().get(new RepasDuCycle(2, diner)))
                .containsExactly(proposition.propose(), salade);
        assertThat(decisions.derniere()).get().satisfies(enregistre -> {
            assertThat(enregistre.versionCycle()).isEqualTo(1);
            assertThat(enregistre.noms()).isEqualTo(new DecisionRecommandation.NomsMets(
                    Optional.of("Ragoût"), proposition.propose().equals(saute) ? "Sauté" : "Riz au poulet"));
        });
        assertThat(decisions.unites()).isEqualTo(1);
    }

    @Test
    void doitEnregistrerUnRefusMotiveSansToucherAuCycleEtNePlusLeProposer() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);
        DecisionEnregistreeVue enregistree = decision().traiter(commande(cycle.id(), proposition, "REFUSEE",
                Optional.of("Le riz revient trop souvent")));

        // Act
        RecommandationsVue relue = lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow();

        // Assert
        assertThat(enregistree.version()).isZero();
        assertThat(relue.recommandations().propositions()).extracting(Proposition::cle).doesNotContain(proposition.cle());
    }

    @Test
    void doitExigerUnMotifPourRefuser() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);

        // Act & Assert
        assertThatThrownBy(() -> decision().traiter(commande(cycle.id(), proposition, "REFUSEE", Optional.of(" "))))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneDecisionInconnue() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);

        // Act & Assert
        assertThatThrownBy(() -> decision().traiter(commande(cycle.id(), proposition, "PEUT-ETRE", Optional.empty())))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitDirePerimeeUnePropositionQuiNEstPlusProposee() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);
        decision().traiter(commande(cycle.id(), proposition, "REFUSEE", Optional.of("Non")));

        // Act & Assert
        assertThatThrownBy(() -> decision().traiter(commande(cycle.id(), proposition, "ACCEPTEE", Optional.empty())))
                .isInstanceOf(PropositionPerimee.class);
    }

    @Test
    void doitRefuserUneDecisionSurUneVersionDepassee() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);
        DeciderRecommandationCommande lue = commande(cycle.id(), proposition, "ACCEPTEE", Optional.empty());
        DeciderRecommandationCommande depassee = new DeciderRecommandationCommande(lue.locataire(), lue.cycle(), lue.choix(), lue.motif(),
                new VersionAgregat(4), lue.auteur());

        // Act & Assert
        assertThatThrownBy(() -> decision().traiter(depassee)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitNeJamaisModifierUnCycleApprouve() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.APPROUVE, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);

        // Act & Assert
        assertThatThrownBy(() -> decision().traiter(commande(cycle.id(), proposition, "ACCEPTEE", Optional.empty())))
                .isInstanceOf(CycleNonModifiable.class);
    }

    @Test
    void doitAccepterUnReemploiDateSansModifierLeCycleApprouve() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.APPROUVE, "2026-11-02");
        UUID surplus = sources.surplus(site, saute, DEBUT, DEBUT.plusDays(3));
        Proposition reemploi = lire(TOUT_LE_TENANT, cycle.id(), Optional.of("reemploi-surplus")).orElseThrow().recommandations()
                .propositions().getFirst();

        // Act
        DecisionEnregistreeVue enregistree = decision().traiter(commande(cycle.id(), reemploi, "ACCEPTEE", Optional.empty()));

        // Assert
        assertThat(enregistree.version()).isZero();
        assertThat(reemploi.surplus()).contains(surplus);
        assertThat(reemplois(TOUT_LE_TENANT).traiter(new ReemploisSiteRequete(locataire, site, DEBUT)).orElseThrow().reemplois())
                .extracting(ReemploisVue.Reemploi::surplusId, ReemploisVue.Reemploi::etat).containsExactly(tuple(surplus, "ACCEPTE"));
    }

    @Test
    void doitListerLesDecisionsDuCycleVisible() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        Proposition proposition = remplacement(lire(TOUT_LE_TENANT, cycle.id(), Optional.empty()).orElseThrow(), ragout);
        decision().traiter(commande(cycle.id(), proposition, "REFUSEE", Optional.of("Non")));
        ListerDecisionsGestionnaire liste = new ListerDecisionsGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles),
                TOUT_LE_TENANT), decisions);

        // Act
        Optional<Page<DecisionRecommandationVue>> page = liste.traiter(new ListerDecisionsRequete(locataire, cycle.id(),
                new Pagination(1, 20)));

        // Assert
        assertThat(page).get().extracting(Page::total).isEqualTo(1L);
    }

    @Test
    void doitTaireLesDecisionsDUnCycleHorsPortee() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        ListerDecisionsGestionnaire liste = new ListerDecisionsGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles),
                HORS_PORTEE), decisions);

        // Act
        Optional<Page<DecisionRecommandationVue>> page = liste.traiter(new ListerDecisionsRequete(locataire, cycle.id(),
                new Pagination(1, 20)));

        // Assert
        assertThat(page).isEmpty();
    }

    @Test
    void doitProposerAuRegistreLeReemploiDansLeCycleApprouveEnCours() {
        // Arrange
        cycle(EtatCycle.BROUILLON, "2026-11-02");
        CycleMenus approuve = cycle(EtatCycle.APPROUVE, "2026-10-26");
        cycle(EtatCycle.APPROUVE, "2026-12-07");
        UUID surplus = sources.surplus(site, ragout, DEBUT, DEBUT.plusDays(3));

        // Act
        ReemploisVue vue = reemplois(TOUT_LE_TENANT).traiter(new ReemploisSiteRequete(locataire, site, DEBUT)).orElseThrow();

        // Assert
        assertThat(vue.cycleId()).contains(approuve.id().valeur());
        assertThat(vue.reemplois()).singleElement().satisfies(reemploi -> {
            assertThat(reemploi.surplusId()).isEqualTo(surplus);
            assertThat(reemploi.etat()).isEqualTo("PROPOSE");
            assertThat(reemploi.service()).contains(new ReemploisVue.Service(DEBUT.plusDays(1), 2, diner.valeur()));
            assertThat(reemploi.remplaceId()).contains(ragout.valeur());
        });
    }

    @Test
    void doitConseillerAuRegistreDeCongelerLeSurplusSansReemploi() {
        // Arrange
        cycle(EtatCycle.BROUILLON, "2026-11-02");
        UUID surplus = sources.surplus(site, pouding, DEBUT, DEBUT);

        // Act
        ReemploisVue vue = reemplois(TOUT_LE_TENANT).traiter(new ReemploisSiteRequete(locataire, site, DEBUT)).orElseThrow();

        // Assert
        assertThat(vue.reemplois()).extracting(ReemploisVue.Reemploi::surplusId, ReemploisVue.Reemploi::etat,
                ReemploisVue.Reemploi::congelerAvant).containsExactly(tuple(surplus, "AUCUN", Optional.of(DEBUT)));
    }

    @Test
    void doitConseillerDeCongelerSansCycleCommence() {
        // Arrange
        cycle(EtatCycle.APPROUVE, "2026-12-07");
        UUID surplus = sources.surplus(site, pouding, DEBUT, DEBUT.plusDays(2));

        // Act
        ReemploisVue vue = reemplois(TOUT_LE_TENANT).traiter(new ReemploisSiteRequete(locataire, site, DEBUT)).orElseThrow();

        // Assert
        assertThat(vue.cycleId()).isEmpty();
        assertThat(vue.reemplois()).extracting(ReemploisVue.Reemploi::surplusId, ReemploisVue.Reemploi::congelerAvant)
                .containsExactly(tuple(surplus, Optional.of(DEBUT.plusDays(2))));
    }

    @Test
    void doitDireRefuseAuRegistreLeReemploiRefuse() {
        // Arrange
        CycleMenus cycle = cycle(EtatCycle.BROUILLON, "2026-11-02");
        sources.surplus(site, saute, DEBUT, DEBUT.plusDays(3));
        Proposition reemploi = lire(TOUT_LE_TENANT, cycle.id(), Optional.of("reemploi-surplus")).orElseThrow().recommandations()
                .propositions().getFirst();
        decision().traiter(commande(cycle.id(), reemploi, "REFUSEE", Optional.of("Le surplus est déjà parti au traiteur")));

        // Act
        ReemploisVue vue = reemplois(TOUT_LE_TENANT).traiter(new ReemploisSiteRequete(locataire, site, DEBUT)).orElseThrow();

        // Assert
        assertThat(vue.reemplois()).extracting(ReemploisVue.Reemploi::etat).containsExactly("REFUSE");
    }

    @Test
    void doitNeRienLireAuRegistreSansSurplus() {
        // Arrange
        cycle(EtatCycle.BROUILLON, "2026-11-02");

        // Act
        ReemploisVue vue = reemplois(TOUT_LE_TENANT).traiter(new ReemploisSiteRequete(locataire, site, DEBUT)).orElseThrow();

        // Assert
        assertThat(vue.reemplois()).isEmpty();
    }

    @Test
    void doitTaireLeRegistreDUnSiteHorsPortee() {
        // Act
        Optional<ReemploisVue> vue = reemplois(HORS_PORTEE).traiter(new ReemploisSiteRequete(locataire, site, DEBUT));

        // Assert
        assertThat(vue).isEmpty();
    }
}
