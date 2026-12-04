package ca.vinaitsolution.vinafoodservice.prevision.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.CeduleDejaDefinie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.ContingentIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.NomContingentDejaUtilise;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.service.PresencesSite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Effectif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NomContingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Domaine des contingents et des cédules (VF-07a, CA-1 à CA-4). */
class PrevisionDomaineTest {

    private static final LocalDate ARRIVEE = LocalDate.parse("2026-11-02");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId camp = PrevisionFabrique.site();

    @Test
    void doitRetirerLesEspacesDuNom() {
        // Act
        NomContingent nom = new NomContingent("  Équipe A  ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Équipe A");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" A ", "X"})
    void doitRefuserUnNomTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomContingent(nom))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nom", "prevision.contingent.nom-invalide"));
    }

    @Test
    void doitRefuserUnNomTropLong() {
        // Arrange
        String nom = "N".repeat(151);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomContingent(nom));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100_000})
    void doitAccepterUnEffectifDansSesBornes(int effectif) {
        // Act
        Effectif accepte = new Effectif(effectif);

        // Assert
        assertThat(accepte.valeur()).isEqualTo(effectif);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 100_001})
    void doitRefuserUnEffectifHorsBornes(int effectif) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Effectif(effectif))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("effectif", "prevision.contingent.effectif-invalide"));
    }

    @Test
    void doitRefuserUnEffectifAbsent() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Effectif(null));
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "60, 60", "14, 7"})
    void doitAccepterUneRotationDansSesBornes(int presents, int absents) {
        // Act
        Rotation rotation = new Rotation(presents, absents);

        // Assert
        assertThat(rotation.duree()).isEqualTo(presents + absents);
    }

    @ParameterizedTest
    @CsvSource(value = {"0, 7", "61, 7", "NUL, 7"}, nullValues = "NUL")
    void doitRefuserDesJoursPresentsHorsBornes(Integer presents, Integer absents) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Rotation(presents, absents))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("joursPresents", "prevision.cedule.jours-presents-invalides"));
    }

    @ParameterizedTest
    @CsvSource(value = {"14, -1", "14, 61", "14, NUL"}, nullValues = "NUL")
    void doitRefuserDesJoursAbsentsHorsBornes(Integer presents, Integer absents) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Rotation(presents, absents))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("joursAbsents", "prevision.cedule.jours-absents-invalides"));
    }

    @Test
    void doitRapporterLesDeuxChampsDUneRotationInvalide() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Rotation(0, -1))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("joursPresents", "joursAbsents");
    }

    @ParameterizedTest
    @CsvSource({"2026-11-01, false", "2026-11-02, true", "2026-11-15, true", "2026-11-16, false", "2026-11-22, false",
            "2026-11-23, true"})
    void doitSuivreLaRotationQuatorzeSept(LocalDate jour, boolean present) {
        // Arrange
        Rotation rotation = new Rotation(14, 7);

        // Act
        boolean estPresent = rotation.estPresent(ARRIVEE, jour);

        // Assert
        assertThat(estPresent).isEqualTo(present);
    }

    @Test
    void doitEtrePresentEnContinuSansJourAbsent() {
        // Arrange
        Rotation continuelle = new Rotation(5, 0);

        // Act
        boolean estPresent = continuelle.estPresent(ARRIVEE, ARRIVEE.plusDays(403));

        // Assert
        assertThat(estPresent).isTrue();
    }

    @Test
    void doitExposerLeContingentEtLeSiteDeLaCedule() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(locataire, "Équipe A", 120);

        // Act
        Cedule cedule = PrevisionFabrique.cedule(contingent, camp, "14-7", "2026-11-02");

        // Assert
        assertThat(List.of(cedule.contingent(), cedule.site())).containsExactly(contingent.id(), camp);
    }

    @ParameterizedTest
    @CsvSource({"2026-11-01, false", "2026-11-02, true", "2026-11-03, true"})
    void doitSavoirSiLaCeduleEstCommencee(LocalDate jour, boolean commencee) {
        // Arrange
        Cedule cedule = PrevisionFabrique.cedule(PrevisionFabrique.contingent(locataire, "Équipe A", 120), camp, "14-7", "2026-11-02");

        // Act
        boolean estCommencee = cedule.estCommenceeLe(jour);

        // Assert
        assertThat(estCommencee).isEqualTo(commencee);
    }

    @Test
    void doitRetenirLaCeduleLaPlusRecenteDeChaqueContingent() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(locataire, "Équipe A", 120);
        Cedule automne = PrevisionFabrique.cedule(contingent, camp, "14-7", "2026-11-02");
        Cedule hiver = PrevisionFabrique.cedule(contingent, camp, "21-7", "2027-01-04");
        Cedule printemps = PrevisionFabrique.cedule(contingent, camp, "7-7", "2027-04-05");
        PresencesSite presences = new PresencesSite(List.of(hiver, automne, printemps));

        // Act
        List<Cedule> enVigueur = presences.enVigueur(LocalDate.parse("2027-02-01"));

        // Assert
        assertThat(enVigueur).containsExactly(hiver);
    }

    @Test
    void doitRetenirLaCeduleLaPlusRecenteQuelQueSoitLOrdre() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(locataire, "Équipe A", 120);
        Cedule automne = PrevisionFabrique.cedule(contingent, camp, "14-7", "2026-11-02");
        Cedule hiver = PrevisionFabrique.cedule(contingent, camp, "21-7", "2027-01-04");
        PresencesSite presences = new PresencesSite(List.of(automne, hiver));

        // Act
        List<Cedule> enVigueur = presences.enVigueur(LocalDate.parse("2027-02-01"));

        // Assert
        assertThat(enVigueur).containsExactly(hiver);
    }

    @Test
    void doitNeRetenirQueLesContingentsPresents() {
        // Arrange
        Cedule construction = PrevisionFabrique.cedule(PrevisionFabrique.contingent(locataire, "Construction", 120), camp, "14-7",
                "2026-11-02");
        Cedule entretien = PrevisionFabrique.cedule(PrevisionFabrique.contingent(locataire, "Entretien", 40), camp, "7-7",
                "2026-11-16");
        PresencesSite presences = new PresencesSite(List.of(construction, entretien));

        // Act
        List<Cedule> presentes = presences.presentes(LocalDate.parse("2026-11-16"));

        // Assert
        assertThat(presentes).containsExactly(entretien);
    }

    @Test
    void doitNommerSesPermissions() {
        // Act
        List<String> codes = List.of(PermissionPrevision.LIRE.code(), PermissionPrevision.ECRIRE.code());

        // Assert
        assertThat(codes).containsExactly("prevision.lire", "prevision.ecrire");
    }

    @Test
    void doitPorterDesCodesDErreurStables() {
        // Act
        List<String> codes = List.of(new ContingentIntrouvable().code(), new NomContingentDejaUtilise().code(),
                new CeduleDejaDefinie().code());

        // Assert
        assertThat(codes).containsExactly("prevision.contingent.introuvable", "prevision.contingent.nom-deja-utilise",
                "prevision.cedule.deja-definie");
    }
}
