package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ComposerRepasGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ControlerCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CoutPrevisionnelRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.HistoriqueCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerMetsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerReglesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ReferencesMenuRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ControlerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CoutPrevisionnelGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.HistoriqueCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerReglesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerStrategiesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ReferencesMenuGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RepasValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariantesValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleLuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.HistoriqueCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsClasseVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RapportControleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferencesMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategieVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePopularite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ParametresCoutMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.PopularitesMenuFixes;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Lectures de la composition des menus sur doublures : cycle lu, contrôles, coût prévisionnel, historique, configuration (VF-08). */
class RequetesCompositionTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur SANS_COUTS = permission -> "cout.lire".equals(permission) ? Optional.of(Set.of()) : Optional.empty();
    private static final AnnuaireAuteurs SANS_NOM = (tenant, auteur) -> Optional.empty();
    private static final PorteeUtilisateur HORS_PORTEE = permission -> Optional.of(Set.of(UUID.randomUUID()));
    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-02");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final CycleMenusRepositoryMemoire cycles = new CycleMenusRepositoryMemoire();
    private final RegleCompositionRepositoryMemoire regles = new RegleCompositionRepositoryMemoire();
    private final ClassementMetsRepositoryMemoire classements = new ClassementMetsRepositoryMemoire();
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final UUID diner = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true);
    private final UUID volaille = bottin.reference(ReferencesMenu.Usage.FAMILLES, "VOLAILLE", true);
    private final UUID plat = bottin.reference(ReferencesMenu.Usage.TYPES_PLAT, "PLAT", true);
    private final RecetteId pate = bottin.mets("Pâté chinois", plat);
    private final RecetteId filet = bottin.mets("Filet mignon", plat);
    private final Controles controles = ApplicationComposition.controles(regles, classements, bottin);
    private final CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-02");

    @Test
    void doitLireUnCycleAvecLesMetsEncoreActifs() {
        // Arrange
        RecetteId retire = CompositionFabrique.recette();
        composerSansValider(List.of(pate, retire));
        LireCycleGestionnaire lecture = new LireCycleGestionnaire(new CycleMenusLectureMemoire(cycles), bottin, TOUT_LE_TENANT, SANS_NOM);

        // Act
        Optional<CycleLuVue> lu = lecture.traiter(new LireCycleRequete(locataire, cycle.id()));

        // Assert
        assertThat(lu).get().satisfies(vue -> assertThat(vue.detail().version()).isEqualTo(1))
                .extracting(vue -> vue.mets().keySet()).isEqualTo(Set.of(pate.valeur()));
    }

    @Test
    void doitControlerUnCycleAuJourDeLHorlogeSansLireLesCoutsSiAucuneRegleNeLesExige() {
        // Arrange
        regles.ajouter(ApplicationComposition.regle(locataire, "non-redondance", CompositionFabrique.familles(Set.of(new FamilleId(volaille))),
                Severite.BLOQUANTE));
        classements.enregistrer(ApplicationComposition.classe(locataire, pate, Set.of(new FamilleId(volaille))), VersionAgregat.INITIALE);
        classements.enregistrer(ApplicationComposition.classe(locataire, filet, Set.of(new FamilleId(volaille))), VersionAgregat.INITIALE);
        composer(List.of(pate, filet));

        // Act
        Optional<RapportControleVue> rapport = controle(TOUT_LE_TENANT).traiter(new ControlerCycleRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        assertThat(rapport).get().satisfies(vue -> assertThat(vue.date()).isEqualTo(AUJOURDHUI))
                .extracting(vue -> vue.rapport().estBloquant()).isEqualTo(true);
        assertThat(bottin.lecturesDeCouts()).isZero();
    }

    @Test
    void doitLireLesCoutsAuSiteEtALaDateQuandUneRegleLesExige() {
        // Arrange
        regles.ajouter(ApplicationComposition.regle(locataire, "equilibre-cout", CompositionFabrique.seuil(Optional.of(1)), Severite.AVERTISSEMENT));
        bottin.cout(pate, "4.00", false, Optional.of("PLUS_CHER"));
        bottin.cout(filet, "19.00", false, Optional.of("PLUS_CHER"));
        composer(List.of(pate, filet));
        LocalDate date = LocalDate.parse("2026-12-01");

        // Act
        Optional<RapportControleVue> rapport = controle(TOUT_LE_TENANT).traiter(new ControlerCycleRequete(locataire, cycle.id(), Optional.of(date)));

        // Assert
        assertThat(rapport).get().satisfies(vue -> assertThat(vue.date()).isEqualTo(date))
                .extracting(vue -> vue.rapport().resultats()).asInstanceOf(InstanceOfAssertFactories.list(ResultatRegle.class))
                .singleElement().extracting(resultat -> resultat.violations().size()).isEqualTo(1);
        assertThat(bottin.lecturesDeCouts()).isEqualTo(1);
    }

    @Test
    void doitRendreUnRapportVideSansRegleNiMetsInconnu() {
        // Arrange
        RecetteId retire = CompositionFabrique.recette();
        regles.ajouter(ApplicationComposition.regle(locataire, "couverture-types", CompositionFabrique.couverture(Set.of(),
                Set.of(new TypePlatId(plat))), Severite.AVERTISSEMENT));
        composerSansValider(List.of(retire));

        // Act
        Optional<RapportControleVue> rapport = controle(TOUT_LE_TENANT).traiter(new ControlerCycleRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        assertThat(rapport).get().extracting(vue -> vue.rapport().estBloquant()).isEqualTo(false);
    }

    @Test
    void doitTaireLesControlesDUnCycleHorsPortee() {
        // Arrange
        cycles.ajouter(cycle);

        // Act
        Optional<RapportControleVue> rapport = controle(HORS_PORTEE).traiter(new ControlerCycleRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        assertThat(rapport).isEmpty();
    }

    @Test
    void doitChiffrerLeCoutPrevisionnelAuxPrixDuSite() {
        // Arrange
        bottin.cout(pate, "4.00", false, Optional.empty());
        bottin.cout(filet, "19.00", true, Optional.empty());
        composer(List.of(pate, filet));

        // Act
        Optional<CoutPrevisionnelVue> cout = cout(TOUT_LE_TENANT).traiter(new CoutPrevisionnelRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        assertThat(cout).get().satisfies(vue -> assertThat(vue.strategie().appliquee()).isEqualTo(PolitiqueCoutConvivePartsEgales.CODE))
                .satisfies(vue -> assertThat(vue.chiffres().couts()).containsOnlyKeys(MetsServi.prevu(pate), MetsServi.prevu(filet)))
                .extracting(vue -> vue.cout().cycle().arrondi(), vue -> vue.cout().cycle().estPartiel())
                .containsExactly(new BigDecimal("11.50"), true);
    }

    @Test
    void doitChiffrerUnCycleSansRepasSansLireLesCouts() {
        // Arrange
        cycles.ajouter(cycle);

        // Act
        Optional<CoutPrevisionnelVue> cout = cout(TOUT_LE_TENANT).traiter(new CoutPrevisionnelRequete(locataire, cycle.id(),
                Optional.of(AUJOURDHUI)));

        // Assert
        assertThat(cout).get().extracting(vue -> vue.chiffres().couts()).isEqualTo(java.util.Map.of());
        assertThat(bottin.lecturesDeCouts()).isZero();
    }

    @Test
    void doitTaireLeCoutPrevisionnelSansLaPermissionDeLireLesCoutsDuSite() {
        // Arrange
        cycles.ajouter(cycle);

        // Act
        Optional<CoutPrevisionnelVue> cout = cout(SANS_COUTS).traiter(new CoutPrevisionnelRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        assertThat(cout).isEmpty();
    }

    @Test
    void doitLireLHistoriqueDuPlusRecentAuPlusAncien() {
        // Arrange
        composer(List.of(pate));
        composer(List.of(filet));
        HistoriqueCycleGestionnaire historique = new HistoriqueCycleGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), TOUT_LE_TENANT), cycles, SANS_NOM);

        // Act
        Optional<HistoriqueCycleVue> page = historique.traiter(new HistoriqueCycleRequete(locataire, cycle.id(), new Pagination(1, 10)));

        // Assert
        assertThat(page).get().extracting(vue -> vue.page().elements()).asInstanceOf(InstanceOfAssertFactories.list(ModificationMenuVue.class))
                .extracting(ModificationMenuVue::choix)
                .containsExactly(new ModificationMenuVue.Choix(List.of(pate.valeur()), List.of(filet.valeur())),
                        new ModificationMenuVue.Choix(List.of(), List.of(pate.valeur())));
    }

    @Test
    void doitTaireLHistoriqueDUnCycleHorsPortee() {
        // Arrange
        cycles.ajouter(cycle);
        HistoriqueCycleGestionnaire historique = new HistoriqueCycleGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), HORS_PORTEE), cycles, SANS_NOM);

        // Act
        Optional<HistoriqueCycleVue> page = historique.traiter(new HistoriqueCycleRequete(locataire, cycle.id(), new Pagination(1, 10)));

        // Assert
        assertThat(page).isEmpty();
    }

    @Test
    void doitListerLesMetsAvecLeurClassementOuAucuneFamille() {
        // Arrange
        classements.enregistrer(ApplicationComposition.classe(locataire, pate, Set.of(new FamilleId(volaille))), VersionAgregat.INITIALE);
        bottin.mets("Soupe aux pois", null);
        ListerMetsGestionnaire lister = new ListerMetsGestionnaire(bottin, classements);

        // Act
        Page<MetsClasseVue> page = lister.traiter(new ListerMetsRequete(locataire, Optional.of(new TypePlatId(plat)), new Pagination(1, 10)));

        // Assert
        assertThat(page.elements()).extracting(vue -> vue.mets().nom(), MetsClasseVue::familles, MetsClasseVue::version)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Filet mignon", Set.of(), 0L),
                        org.assertj.core.groups.Tuple.tuple("Pâté chinois", Set.of(volaille), 1L));
    }

    @Test
    void doitListerLesReglesDuTenant() {
        // Arrange
        regles.ajouter(ApplicationComposition.regle(locataire, "repetition", CompositionFabrique.seuil(Optional.of(3)), Severite.AVERTISSEMENT));

        // Act
        List<RegleVue> lues = new ListerReglesGestionnaire(regles).traiter(new ListerReglesRequete(locataire));

        // Assert
        assertThat(lues).singleElement().extracting(RegleVue::strategie, RegleVue::version).containsExactly("repetition", 0L);
    }

    @Test
    void doitListerLesSixStrategiesEtLeursBornes() {
        // Act
        List<StrategieVue> strategies = new ListerStrategiesGestionnaire(ApplicationComposition.registre()).traiter();

        // Assert
        assertThat(strategies).extracting(StrategieVue::code)
                .containsExactly("couverture-types", "equilibre-cout", "harmonie", "non-redondance", "popularite-minimale",
                        "repetition");
        assertThat(strategies).filteredOn(strategie -> "repetition".equals(strategie.code())).singleElement()
                .extracting(StrategieVue::seuil).isEqualTo(Optional.of(new BornesSeuil(1, 120)));
    }

    @Test
    void doitLireLesReferentielsDuMenuRetiresCompris() {
        // Arrange
        bottin.reference(ReferencesMenu.Usage.FAMILLES, "ANCIENNE", false);

        // Act
        ReferencesMenuVue references = new ReferencesMenuGestionnaire(bottin).traiter(new ReferencesMenuRequete(locataire));

        // Assert
        assertThat(references.typesRepas()).hasSize(1);
        assertThat(references.familles()).hasSize(2);
        assertThat(references.typesPlat()).hasSize(1);
    }

    private ControlerCycleGestionnaire controle(PorteeUtilisateur portee) {
        return new ControlerCycleGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), portee), controles, horloge);
    }

    private CoutPrevisionnelGestionnaire cout(PorteeUtilisateur portee) {
        return new CoutPrevisionnelGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), portee),
                new CoutPrevisionnelGestionnaire.Sources(bottin, bottin, new PopularitesDuCycle(new PopularitesMenuFixes())),
                new CoutPrevisionnelGestionnaire.Strategies(new ParametresCoutMemoire(), new RegistreCoutConvive(
                        List.of(new PolitiqueCoutConvivePartsEgales(), new PolitiqueCoutConvivePopularite()))), horloge);
    }

    /** Compose le dîner du jour 1 sans passer par la validation (un mets peut avoir perdu sa version active depuis). */
    private void composerSansValider(List<RecetteId> choix) {
        cycle.composer(new RepasDuCycle(1, new TypeRepasId(diner)), new ChoixRepas(choix), Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        cycles.ajouter(cycle);
    }

    /** Compose le dîner du jour 1 sur la version courante (ajoute le cycle à la première composition). */
    private void composer(List<RecetteId> choix) {
        if (cycles.charger(locataire, cycle.id()).isEmpty()) {
            cycles.ajouter(cycle);
        }
        long version = cycles.charger(locataire, cycle.id()).orElseThrow().revision().version().numero();
        ComposerRepasGestionnaire composition = new ComposerRepasGestionnaire(new AccesCycle(cycles, TOUT_LE_TENANT),
                new RepasValidation(bottin, bottin, new VariantesValidation(bottin)), horloge);
        composition.traiter(new ComposerRepasCommande(locataire, cycle.id(), new ComposerRepasCommande.Repas(1, diner,
                choix.stream().map(RecetteId::valeur).toList()), Optional.empty(), new VersionAgregat(version), CompositionFabrique.CHEF));
    }
}
