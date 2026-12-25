package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CalendrierCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerCyclesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerJourneesThematiquesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ProposerCalageRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CalendrierCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerCyclesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ListerJourneesThematiquesGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ProposerCalageGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CalageVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CalendrierCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleLuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourCalendrierVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeThematiqueVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresenceContingentVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesJourVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalageSemaineComplete;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SitesMenuFixes;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lectures des cycles : calendrier, durée proposée, liste, détail, journées thématiques (VF-07b, CA-8 à CA-11). */
class RequetesMenuTest {

    private static final AnnuaireAuteurs SANS_NOM = (tenant, auteur) -> Optional.empty();
    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final UUID CAMP = UUID.randomUUID();
    private static final SitesMenu SITES = SitesMenuFixes.ouverts(CAMP);
    private static final LocalDate DEBUT = LocalDate.parse("2026-11-02");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CycleMenusRepositoryMemoire memoire = new CycleMenusRepositoryMemoire();
    private final RotationsFixes rotations = new RotationsFixes();
    private final CycleMenusLectureMemoire lecture = new CycleMenusLectureMemoire(memoire);
    private final CalendrierCycleGestionnaire calendrier = new CalendrierCycleGestionnaire(lecture, rotations, TOUT_LE_TENANT);
    private final ProposerCalageGestionnaire calage = new ProposerCalageGestionnaire(SITES, rotations, TOUT_LE_TENANT,
            new PolitiqueCalageSemaineComplete());

    @Test
    void doitDonnerLeJourDuCycleLaJourneeDExceptionEtLesPresentsDeChaqueDate() {
        // Arrange
        JourneeThematiqueId pates = MenuFabrique.journee();
        CycleMenus cycle = cycle();
        cycle.prevoirException(2, pates);
        memoire.mettreAJour(cycle);
        PresenceContingentVue equipe = new PresenceContingentVue(UUID.randomUUID(), "Équipe A", 120);
        PresenceContingentVue entretien = new PresenceContingentVue(UUID.randomUUID(), "Entretien", 40);
        rotations.presences(new PresencesJourVue(DEBUT.plusDays(1), List.of(equipe, entretien)));

        // Act
        CalendrierCycleVue vue = calendrier.traiter(periode(cycle.id(), DEBUT.minusDays(1), DEBUT.plusDays(1)));

        // Assert
        assertThat(vue.jours()).containsExactly(
                new JourCalendrierVue(DEBUT.minusDays(1), OptionalInt.empty(), Optional.empty(), List.of()),
                new JourCalendrierVue(DEBUT, OptionalInt.of(1), Optional.empty(), List.of()),
                new JourCalendrierVue(DEBUT.plusDays(1), OptionalInt.of(2), Optional.of(pates.valeur()), List.of(equipe, entretien)));
    }

    @Test
    void doitSommerLEffectifPrevuDesPresents() {
        // Arrange
        JourCalendrierVue jour = new JourCalendrierVue(DEBUT, OptionalInt.of(1), Optional.empty(),
                List.of(new PresenceContingentVue(UUID.randomUUID(), "Équipe A", 120),
                        new PresenceContingentVue(UUID.randomUUID(), "Entretien", 40)));

        // Act
        int effectif = jour.effectifPrevu();

        // Assert
        assertThat(effectif).isEqualTo(160);
    }

    @ParameterizedTest
    @CsvSource({"2026-11-02, 2026-11-01, au", "2026-11-02, 2027-01-03, au"})
    void doitRefuserUnePeriodeInverseeOuTropLongue(LocalDate du, LocalDate au, String champ) {
        // Arrange
        CalendrierCycleRequete requete = periode(new CycleId(UUID.randomUUID()), du, au);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calendrier.traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp(champ, "menu.calendrier.periode-invalide"));
    }

    @Test
    void doitAccepterUnePeriodeDeSoixanteDeuxJours() {
        // Arrange
        CycleMenus cycle = cycle();

        // Act
        CalendrierCycleVue vue = calendrier.traiter(periode(cycle.id(), DEBUT, DEBUT.plusDays(61)));

        // Assert
        assertThat(vue.jours()).hasSize(62);
    }

    @Test
    void doitExigerLePremierJourDeLaPeriode() {
        // Arrange
        CalendrierCycleRequete requete = new CalendrierCycleRequete(locataire, new CycleId(UUID.randomUUID()), Optional.empty(),
                Optional.of(DEBUT));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calendrier.traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("du");
    }

    @Test
    void doitExigerLeDernierJourDeLaPeriode() {
        // Arrange
        CalendrierCycleRequete requete = new CalendrierCycleRequete(locataire, new CycleId(UUID.randomUUID()), Optional.of(DEBUT),
                Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calendrier.traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("au");
    }

    @Test
    void doitTraiterLeCalendrierDUnCycleHorsPorteeCommeIntrouvable() {
        // Arrange
        CycleMenus cycle = cycle();
        CalendrierCycleGestionnaire horsPortee = new CalendrierCycleGestionnaire(lecture, rotations,
                permission -> Optional.of(Set.of()));
        CalendrierCycleRequete requete = periode(cycle.id(), DEBUT, DEBUT);

        // Act & Assert
        assertThatExceptionOfType(CycleIntrouvable.class).isThrownBy(() -> horsPortee.traiter(requete));
    }

    @Test
    void doitProposerUneDureeExpliqueeParLesCedulesDuSite() {
        // Arrange
        rotations.sejours(14, 10);

        // Act
        CalageVue vue = calage.traiter(new ProposerCalageRequete(locataire, Optional.of(CAMP), Optional.of(DEBUT)));

        // Assert
        assertThat(List.of(vue.sejourLePlusLong(), vue.dureeProposee(), OptionalInt.of(vue.cedules().size()), vue.regle()))
                .containsExactly(OptionalInt.of(14), OptionalInt.of(14), OptionalInt.of(2), "SEMAINE_COMPLETE");
    }

    @Test
    void doitNeRienProposerSansCedule() {
        // Act
        CalageVue vue = calage.traiter(new ProposerCalageRequete(locataire, Optional.of(CAMP), Optional.of(DEBUT)));

        // Assert
        assertThat(vue).isEqualTo(new CalageVue(OptionalInt.empty(), OptionalInt.empty(), List.of(), "SEMAINE_COMPLETE"));
    }

    @Test
    void doitExigerUnSiteConnuEtUnPremierJourPourProposerUneDuree() {
        // Arrange
        ProposerCalageRequete requete = new ProposerCalageRequete(locataire, Optional.of(UUID.randomUUID()), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calage.traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", "menu.cycle.site-inconnu"), new ErreurChamp("debut", "menu.cycle.debut-requis"));
    }

    @Test
    void doitRefuserDeProposerPourUnSiteHorsPortee() {
        // Arrange
        ProposerCalageGestionnaire horsPortee = new ProposerCalageGestionnaire(SITES, rotations, permission -> Optional.of(Set.of()),
                new PolitiqueCalageSemaineComplete());
        ProposerCalageRequete requete = new ProposerCalageRequete(locataire, Optional.of(CAMP), Optional.of(DEBUT));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> horsPortee.traiter(requete));
    }

    @Test
    void doitListerLeSiteDemandeDansLaPortee() {
        // Arrange
        cycle();
        autreCycle();
        ListerCyclesGestionnaire liste = new ListerCyclesGestionnaire(lecture, permission -> Optional.of(Set.of(CAMP)));

        // Act
        Page<CycleVue> page = liste.traiter(new ListerCyclesRequete(locataire, Optional.of(CAMP), new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).extracting(CycleVue::siteId).containsExactly(CAMP);
    }

    @Test
    void doitNeRienListerPourUnSiteDemandeHorsDeLaPortee() {
        // Arrange
        UUID ailleurs = autreCycle();
        ListerCyclesGestionnaire liste = new ListerCyclesGestionnaire(lecture, permission -> Optional.of(Set.of(CAMP)));

        // Act
        Page<CycleVue> page = liste.traiter(new ListerCyclesRequete(locataire, Optional.of(ailleurs), new Pagination(1, 20)));

        // Assert
        assertThat(page.total()).isZero();
    }

    @Test
    void doitListerLesSitesDeLaPorteeSansSiteDemande() {
        // Arrange
        cycle();
        autreCycle();
        ListerCyclesGestionnaire liste = new ListerCyclesGestionnaire(lecture, permission -> Optional.of(Set.of(CAMP)));

        // Act
        Page<CycleVue> page = liste.traiter(new ListerCyclesRequete(locataire, Optional.empty(), new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).extracting(CycleVue::siteId).containsExactly(CAMP);
    }

    @Test
    void doitListerLeSiteDemandeSansPorteeRestreinte() {
        // Arrange
        cycle();
        UUID ailleurs = autreCycle();
        ListerCyclesGestionnaire liste = new ListerCyclesGestionnaire(lecture, TOUT_LE_TENANT);

        // Act
        Page<CycleVue> page = liste.traiter(new ListerCyclesRequete(locataire, Optional.of(ailleurs), new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).extracting(CycleVue::siteId).containsExactly(ailleurs);
    }

    @Test
    void doitNeLireQueLesCyclesDeLaPortee() {
        // Arrange
        CycleMenus cycle = cycle();
        LireCycleGestionnaire horsPortee = new LireCycleGestionnaire(lecture, new BottinMenuFixe(), permission -> Optional.of(Set.of(UUID.randomUUID())), SANS_NOM);

        // Act
        Optional<CycleLuVue> lu = horsPortee.traiter(new LireCycleRequete(locataire, cycle.id()));

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    void doitLireUnCycleDeLaPortee() {
        // Arrange
        CycleMenus cycle = cycle();
        LireCycleGestionnaire lireCycle = new LireCycleGestionnaire(lecture, new BottinMenuFixe(), TOUT_LE_TENANT, SANS_NOM);

        // Act
        Optional<CycleLuVue> lu = lireCycle.traiter(new LireCycleRequete(locataire, cycle.id()));

        // Assert
        assertThat(lu).isPresent();
    }

    @Test
    void doitListerLesJourneesThematiquesDuCatalogueDesigne() {
        // Arrange
        JourneeThematiqueVue pates = new JourneeThematiqueVue(UUID.randomUUID(), "BAR_A_PATES", Map.of("fr-CA", "Bar à pâtes"), true);
        ListerJourneesThematiquesGestionnaire liste = new ListerJourneesThematiquesGestionnaire(tenant -> List.of(pates));

        // Act
        List<JourneeThematiqueVue> journees = liste.traiter(new ListerJourneesThematiquesRequete(locataire));

        // Assert
        assertThat(journees).containsExactly(pates);
    }

    private CycleMenus cycle() {
        CycleMenus cycle = MenuFabrique.brouillon(locataire, new SiteId(CAMP), 14, "2026-11-02");
        memoire.ajouter(cycle);
        return cycle;
    }

    private UUID autreCycle() {
        CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-09");
        memoire.ajouter(cycle);
        return cycle.site().valeur();
    }

    private CalendrierCycleRequete periode(CycleId cycle, LocalDate du, LocalDate au) {
        return new CalendrierCycleRequete(locataire, cycle, Optional.of(du), Optional.of(au));
    }
}
