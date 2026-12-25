package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.CreerCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.PrevoirJourneeExceptionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.RetirerJourneeExceptionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.CreerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.PrevoirJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.RetirerJourneeExceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.JourneesThematiques;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeThematiqueVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalageSemaineComplete;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SitesMenuFixes;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Création des cycles et journées d'exception sur doublures (VF-07b, CA-6, CA-7, CA-9). */
class CommandesMenuTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final UUID CAMP = UUID.randomUUID();
    private static final SitesMenu SITES = SitesMenuFixes.ouverts(CAMP);
    private static final JourneeThematiqueVue PATES = new JourneeThematiqueVue(UUID.randomUUID(), "BAR_A_PATES",
            Map.of("fr-CA", "Bar à pâtes"), true);
    private static final JourneeThematiqueVue RETIREE = new JourneeThematiqueVue(UUID.randomUUID(), "FONDUE",
            Map.of("fr-CA", "Fondue"), false);
    private static final JourneesThematiques JOURNEES = tenant -> List.of(PATES, RETIREE);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CycleMenusRepositoryMemoire memoire = new CycleMenusRepositoryMemoire();
    private final RotationsFixes rotations = new RotationsFixes();
    private final CreerCycleGestionnaire creation = creation(TOUT_LE_TENANT);
    private final PrevoirJourneeExceptionGestionnaire prevision = new PrevoirJourneeExceptionGestionnaire(memoire, JOURNEES,
            TOUT_LE_TENANT);
    private final RetirerJourneeExceptionGestionnaire retrait = new RetirerJourneeExceptionGestionnaire(memoire, TOUT_LE_TENANT);

    @Test
    void doitCreerUnCycleEnBrouillonCaleSurLesCedules() {
        // Arrange
        rotations.sejours(14, 7);

        // Act
        CycleId id = creation.traiter(commande(Optional.of(CAMP), 14, Optional.of(LocalDate.parse("2026-11-02"))));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(CycleMenus::etat).isEqualTo(EtatCycle.BROUILLON);
    }

    @Test
    void doitAdmettreToutesLesDureesSansCedule() {
        // Act
        CycleId id = creation.traiter(commande(Optional.of(CAMP), 1, Optional.of(LocalDate.parse("2026-11-02"))));

        // Assert
        assertThat(memoire.charger(locataire, id)).isPresent();
    }

    @Test
    void doitRefuserUneDureeQuiNeCouvrePasLeSejourLePlusLong() {
        // Arrange
        rotations.sejours(14, 21);
        CreerCycleCommande commande = commande(Optional.of(CAMP), 14, Optional.of(LocalDate.parse("2026-11-02")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("dureeJours", "menu.cycle.duree-inferieure-au-sejour"));
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDUnCycle() {
        // Arrange
        CreerCycleCommande commande = new CreerCycleCommande(locataire, Optional.empty(), "C",
                new CreerCycleCommande.Periode(0, Optional.empty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("nom", "dureeJours", "debut", "siteId");
    }

    @Test
    void doitNeSignalerQueLaDureeInvalideSurUnSiteConnu() {
        // Arrange
        rotations.sejours(14);
        CreerCycleCommande commande = commande(Optional.of(CAMP), 0, Optional.of(LocalDate.parse("2026-11-02")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("dureeJours", "menu.cycle.duree-invalide"));
    }

    @Test
    void doitNeSignalerQueLePremierJourManquantSurUnSiteConnu() {
        // Arrange
        rotations.sejours(21);
        CreerCycleCommande commande = commande(Optional.of(CAMP), 14, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("debut", "menu.cycle.debut-requis"));
    }

    @Test
    void doitRefuserUnSiteFermeOuInconnu() {
        // Arrange
        CreerCycleCommande commande = commande(Optional.of(UUID.randomUUID()), 14, Optional.of(LocalDate.parse("2026-11-02")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", "menu.cycle.site-inconnu"));
    }

    @Test
    void doitRefuserUnSiteHorsDeLaPortee() {
        // Arrange
        CreerCycleGestionnaire horsPortee = creation(permission -> Optional.of(Set.of(UUID.randomUUID())));
        CreerCycleCommande commande = commande(Optional.of(CAMP), 14, Optional.of(LocalDate.parse("2026-11-02")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> horsPortee.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("siteId");
    }

    @Test
    void doitPrevoirUneJourneeDExceptionEnVigueur() {
        // Arrange
        CycleMenus cycle = cycle();

        // Act
        prevision.traiter(new PrevoirJourneeExceptionCommande(locataire, cycle.id(), 5, Optional.of(PATES.id())));

        // Assert
        assertThat(memoire.charger(locataire, cycle.id())).get().extracting(CycleMenus::exceptions)
                .isEqualTo(Map.of(5, new JourneeThematiqueId(PATES.id())));
    }

    @Test
    void doitRefuserUneJourneeRetireeOuAbsenteEtUnJourHorsDuCycle() {
        // Arrange
        CycleMenus cycle = cycle();
        PrevoirJourneeExceptionCommande commande = new PrevoirJourneeExceptionCommande(locataire, cycle.id(), 15,
                Optional.of(RETIREE.id()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> prevision.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("jour", "menu.exception.jour-hors-cycle"),
                        new ErreurChamp("journeeThematiqueId", "menu.exception.journee-inconnue"));
    }

    @Test
    void doitRefuserUneJourneeAbsente() {
        // Arrange
        CycleMenus cycle = cycle();
        PrevoirJourneeExceptionCommande commande = new PrevoirJourneeExceptionCommande(locataire, cycle.id(), 5, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> prevision.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("journeeThematiqueId");
    }

    @Test
    void doitTraiterUnCycleHorsDeLaPorteeCommeIntrouvable() {
        // Arrange
        CycleMenus cycle = cycle();
        PrevoirJourneeExceptionGestionnaire horsPortee = new PrevoirJourneeExceptionGestionnaire(memoire, JOURNEES,
                permission -> Optional.of(Set.of()));
        PrevoirJourneeExceptionCommande commande = new PrevoirJourneeExceptionCommande(locataire, cycle.id(), 5,
                Optional.of(PATES.id()));

        // Act & Assert
        assertThatExceptionOfType(CycleIntrouvable.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    @Test
    void doitRetirerUneJourneeDException() {
        // Arrange
        CycleMenus cycle = cycle();
        prevision.traiter(new PrevoirJourneeExceptionCommande(locataire, cycle.id(), 5, Optional.of(PATES.id())));

        // Act
        retrait.traiter(new RetirerJourneeExceptionCommande(locataire, cycle.id(), 5));

        // Assert
        assertThat(memoire.charger(locataire, cycle.id())).get().extracting(CycleMenus::exceptions).isEqualTo(Map.of());
    }

    @Test
    void doitRefuserDeRetirerDansUnCycleDUnAutreTenant() {
        // Arrange
        CycleMenus cycle = cycle();
        RetirerJourneeExceptionCommande commande = new RetirerJourneeExceptionCommande(new LocataireId(UUID.randomUUID()),
                cycle.id(), 5);

        // Act & Assert
        assertThatExceptionOfType(CycleIntrouvable.class).isThrownBy(() -> retrait.traiter(commande));
    }

    private CycleMenus cycle() {
        CycleMenus cycle = MenuFabrique.brouillon(locataire, new SiteId(CAMP), 14, "2026-11-02");
        memoire.ajouter(cycle);
        return cycle;
    }

    private CreerCycleGestionnaire creation(PorteeUtilisateur portee) {
        CreerCycleGestionnaire.Services services = new CreerCycleGestionnaire.Services(memoire, UUID::randomUUID,
                new PolitiqueCalageSemaineComplete());
        return new CreerCycleGestionnaire(services, SITES, rotations, portee);
    }

    private CreerCycleCommande commande(Optional<UUID> site, int duree, Optional<LocalDate> debut) {
        return new CreerCycleCommande(locataire, site, "Cycle d'hiver", new CreerCycleCommande.Periode(duree, debut));
    }
}
