package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireDejaActif;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireDejaSuspendu;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.LanguesActives;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.SujetAdministrateur;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Invariants d'un tenant (MT-01, règles 1 et 2). */
class LocataireDomaineTest {

    private final Locataire locataire = LocataireFabrique.locataire("cisss-outaouais");

    @Test
    void doitNaitreActif() {
        // Act
        boolean actif = locataire.estActif();

        // Assert
        assertThat(actif).isTrue();
        assertThat(locataire.suspension()).isEmpty();
    }

    @Test
    void doitSeSuspendreAvecUnMotif() {
        // Act
        locataire.suspendre(new MotifSuspension("  Contrat résilié par l'établissement  "));

        // Assert
        assertThat(locataire.estActif()).isFalse();
        assertThat(locataire.suspension()).contains(new MotifSuspension("Contrat résilié par l'établissement"));
    }

    @Test
    void doitRefuserDeSuspendreUnTenantSuspendu() {
        // Arrange
        locataire.suspendre(new MotifSuspension("Contrat résilié par l'établissement"));
        MotifSuspension motif = new MotifSuspension("Seconde suspension demandée");

        // Act & Assert
        assertThatExceptionOfType(LocataireDejaSuspendu.class).isThrownBy(() -> locataire.suspendre(motif))
                .extracting(LocataireDejaSuspendu::code).isEqualTo("locataire.deja-suspendu");
    }

    @Test
    void doitSeReactiver() {
        // Arrange
        locataire.suspendre(new MotifSuspension("Contrat résilié par l'établissement"));

        // Act
        locataire.reactiver();

        // Assert
        assertThat(locataire.estActif()).isTrue();
    }

    @Test
    void doitRefuserDeReactiverUnTenantActif() {
        // Act & Assert
        assertThatExceptionOfType(LocataireDejaActif.class).isThrownBy(locataire::reactiver);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cisss-outaouais", "ab", "a1-b2"})
    void doitAccepterUnCodeConforme(String code) {
        // Act
        CodeLocataire valeur = new CodeLocataire(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"a", "-cisss", "CISSS", "cisss outaouais", "a1234567890123456789012345678901234567890"})
    void doitRefuserUnCodeNonConforme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeLocataire(code))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("code", "locataire.code-invalide"));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 150})
    void doitAccepterUnNomAuxBornes(int longueur) {
        // Act
        NomLocataire nom = new NomLocataire("n".repeat(longueur));

        // Assert
        assertThat(nom.valeur()).hasSize(longueur);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" a "})
    void doitRefuserUnNomTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomLocataire(nom));
    }

    @Test
    void doitRefuserUnNomTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomLocataire("n".repeat(151)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"fr-CA", "fr-CA,en-CA", "en-CA,fr-CA"})
    void doitAccepterDesLanguesAvecLeFrancaisCanadien(String langues) {
        // Act
        LanguesActives valeur = new LanguesActives(Arrays.asList(langues.split(",")));

        // Assert
        assertThat(valeur.valeurs()).containsExactly(langues.split(","));
    }

    @ParameterizedTest
    @ValueSource(strings = {"en-CA", "fr-CA,es-ES", "fr-CA,fr-CA"})
    void doitRefuserDesLanguesSansFrancaisInconnuesOuEnDouble(String langues) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new LanguesActives(Arrays.asList(langues.split(","))))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("languesActives", "locataire.langues-invalides"));
    }

    @Test
    void doitRefuserDesLanguesAbsentes() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new LanguesActives(null));
    }

    @Test
    void doitAccepterUnFuseauIana() {
        // Act
        FuseauHoraire fuseau = new FuseauHoraire("America/Toronto");

        // Assert
        assertThat(fuseau.valeur()).isEqualTo("America/Toronto");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UTC", "America/Gatineau-Inconnue", "+05:00", "america/toronto"})
    void doitRefuserUnFuseauInconnuOuNonIana(String fuseau) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FuseauHoraire(fuseau))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("fuseauHoraire", "locataire.fuseau-invalide"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"admin cisss", "é"})
    void doitRefuserUnSujetNonImprimable(String sujet) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SujetAdministrateur(sujet));
    }

    @Test
    void doitRefuserUnSujetDePlusDeDeuxCentsCaracteres() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SujetAdministrateur("a".repeat(201)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"Court", "  Neuf car. "})
    void doitRefuserUnMotifTropCourt(String motif) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifSuspension(motif));
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifSuspension("m".repeat(501)));
    }

    @Test
    void doitConserverLesLanguesSansCopieModifiable() {
        // Arrange
        List<String> saisies = new ArrayList<>(List.of("fr-CA"));

        // Act
        LanguesActives langues = new LanguesActives(saisies);

        // Assert
        assertThat(langues.valeurs()).isUnmodifiable();
    }
}
