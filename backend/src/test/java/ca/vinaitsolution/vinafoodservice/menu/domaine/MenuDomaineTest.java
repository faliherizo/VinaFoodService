package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalageSemaineComplete;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Calage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Domaine des cycles de menus, du calage et des journées d'exception (VF-07b, CA-6 à CA-10). */
class MenuDomaineTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId camp = MenuFabrique.site();
    private final PolitiqueCalage calage = new PolitiqueCalageSemaineComplete();

    @Test
    void doitRetirerLesEspacesDuNomDuCycle() {
        // Act
        NomCycle nom = new NomCycle("  Cycle d'hiver  ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Cycle d'hiver");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " C ")
    void doitRefuserUnNomDeCycleTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomCycle(nom))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nom", "menu.cycle.nom-invalide"));
    }

    @Test
    void doitRefuserUnNomDeCycleTropLong() {
        // Arrange
        String nom = "C".repeat(151);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomCycle(nom));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -3, 121})
    void doitRefuserUneDureeHorsBornes(int jours) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DureeCycle(jours))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("dureeJours", "menu.cycle.duree-invalide"));
    }

    @Test
    void doitRefuserUneDureeAbsente() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DureeCycle(null));
    }

    @ParameterizedTest
    @CsvSource({"0, false", "1, true", "14, true", "15, false"})
    void doitSavoirSiUnJourAppartientAuCycle(int jour, boolean contenu) {
        // Arrange
        DureeCycle duree = new DureeCycle(14);

        // Act
        boolean contient = duree.contient(jour);

        // Assert
        assertThat(contient).isEqualTo(contenu);
    }

    @ParameterizedTest
    @CsvSource({"BROUILLON, true", "EN_VALIDATION, false", "APPROUVE, false", "RETOURNE, true"})
    void doitNeModifierQueLeBrouillonEtLeCycleRetourne(EtatCycle etat, boolean modifiable) {
        // Act
        boolean estModifiable = etat.estModifiable();

        // Assert
        assertThat(estModifiable).isEqualTo(modifiable);
    }

    @Test
    void doitPublierLeCodeDeSaRegle() {
        // Act
        String regle = calage.regle();

        // Assert
        assertThat(regle).isEqualTo("SEMAINE_COMPLETE");
    }

    @ParameterizedTest
    @CsvSource({"2026-11-02, 0", "2026-11-03, 1", "2026-11-09, 7", "2026-11-10, 1"})
    void doitDonnerLeJourDuCycleSansLAgregat(LocalDate date, int attendu) {
        // Arrange
        DureeCycle semaine = new DureeCycle(7);

        // Act
        OptionalInt jour = semaine.jourDuCycle(LocalDate.parse("2026-11-03"), date);

        // Assert
        assertThat(jour.orElse(0)).isEqualTo(attendu);
    }

    @Test
    void doitNeRienProposerSansCedule() {
        // Act
        Calage evalue = calage.evaluer(List.of());

        // Assert
        assertThat(evalue).isEqualTo(Calage.sansCedule());
    }

    @ParameterizedTest
    @CsvSource({"14, 14", "10, 14", "15, 21", "1, 7", "60, 63"})
    void doitProposerLePlusPetitMultipleDeSeptQuiCouvreLeSejour(int sejour, int propose) {
        // Act
        Calage evalue = calage.evaluer(List.of(sejour, 1));

        // Assert
        assertThat(evalue).isEqualTo(new Calage(OptionalInt.of(sejour), OptionalInt.of(propose)));
    }

    @ParameterizedTest
    @CsvSource({"14, true", "21, true", "13, false"})
    void doitCalerLaDureeSurLeSejourLePlusLong(int duree, boolean cale) {
        // Act
        boolean estCale = calage.estCale(new DureeCycle(duree), List.of(7, 14));

        // Assert
        assertThat(estCale).isEqualTo(cale);
    }

    @Test
    void doitAdmettreToutesLesDureesSansCedule() {
        // Act
        boolean estCale = calage.estCale(new DureeCycle(1), List.of());

        // Assert
        assertThat(estCale).isTrue();
    }

    @Test
    void doitNaitreEnBrouillonSansException() {
        // Act
        CycleMenus cycle = MenuFabrique.brouillon(locataire, camp, 14, "2026-11-02");

        // Assert
        assertThat(List.of(cycle.etat(), cycle.exceptions(), cycle.site(), cycle.locataire()))
                .containsExactly(EtatCycle.BROUILLON, Map.of(), camp, locataire);
    }

    @ParameterizedTest
    @CsvSource({"2026-11-01, 0", "2026-11-02, 1", "2026-11-15, 14", "2026-11-16, 1", "2026-11-17, 2", "2027-01-11, 1"})
    void doitDonnerLeJourDuCycleDUneDate(LocalDate date, int attendu) {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(locataire, camp, 14, "2026-11-02");

        // Act
        OptionalInt jour = cycle.jourDuCycle(date);

        // Assert
        assertThat(jour.orElse(0)).isEqualTo(attendu);
    }

    @Test
    void doitPrevoirEtRemplacerUneJourneeDException() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(locataire, camp, 14, "2026-11-02");
        JourneeThematiqueId bbq = MenuFabrique.journee();
        cycle.prevoirException(5, MenuFabrique.journee());

        // Act
        cycle.prevoirException(5, bbq);

        // Assert
        assertThat(cycle.exception(5)).contains(bbq);
    }

    @Test
    void doitRetirerUneJourneeDException() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(locataire, camp, 14, "2026-11-02");
        cycle.prevoirException(5, MenuFabrique.journee());

        // Act
        cycle.retirerException(5);

        // Assert
        assertThat(cycle.exception(5)).isEmpty();
    }

    @Test
    void doitListerLesJourneesDExceptionParJourCroissant() {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(locataire, camp, 14, "2026-11-02");
        cycle.prevoirException(12, MenuFabrique.journee());
        cycle.prevoirException(3, MenuFabrique.journee());

        // Act
        List<Integer> jours = List.copyOf(cycle.exceptions().keySet());

        // Assert
        assertThat(jours).containsExactly(3, 12);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 15})
    void doitRefuserUnJourHorsDuCycle(int jour) {
        // Arrange
        CycleMenus cycle = MenuFabrique.brouillon(locataire, camp, 14, "2026-11-02");
        JourneeThematiqueId journee = MenuFabrique.journee();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cycle.prevoirException(jour, journee))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("jour", "menu.exception.jour-hors-cycle"));
    }

    @ParameterizedTest
    @EnumSource(value = EtatCycle.class, names = {"EN_VALIDATION", "APPROUVE"})
    void doitRefuserDeModifierUnCycleEnValidationOuApprouve(EtatCycle etat) {
        // Arrange
        CycleMenus cycle = MenuFabrique.cycle(locataire, etat, Map.of(5, MenuFabrique.journee()));

        // Act & Assert
        assertThatExceptionOfType(CycleNonModifiable.class).isThrownBy(() -> cycle.retirerException(5));
    }

    @Test
    void doitNommerSesPermissionsEtSesErreurs() {
        // Act
        List<String> codes = List.of(PermissionMenu.LIRE.code(), PermissionMenu.ECRIRE.code(), new CycleIntrouvable().code(),
                new CycleNonModifiable().code());

        // Assert
        assertThat(codes).containsExactly("menu.lire", "menu.ecrire", "menu.cycle.introuvable", "menu.cycle.non-modifiable");
    }
}
