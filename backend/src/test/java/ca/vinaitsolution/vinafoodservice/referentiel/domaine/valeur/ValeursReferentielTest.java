package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValeursReferentielTest {

    @ParameterizedTest
    @ValueSource(strings = {"NAS", "MATRICULE", "SITE-HULL", "ID_SOURCE2"})
    void doitAccepterUnCodeConforme(String code) {
        // Act
        CodeTypeIdentifiant valeur = new CodeTypeIdentifiant(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"nas", "N", "1NAS", "NAS ESPACE", "CODE-BEAUCOUP-TROP-LONG-POUR-ETRE-ACCEPTE"})
    void doitRefuserUnCodeNonConforme(String code) {
        // Act & Assert
        assertThatThrownBy(() -> new CodeTypeIdentifiant(code)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("code", CodeTypeIdentifiant.INVALIDE));
    }

    @Test
    void doitExigerLeLibelleFrancais() {
        // Act & Assert
        assertThatThrownBy(() -> new Libelles(Map.of("en-CA", "SIN"))).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("libelles", Libelles.REFERENCE_ABSENTE));
    }

    @Test
    void doitRefuserDesLibellesAbsents() {
        // Act & Assert
        assertThatThrownBy(() -> new Libelles(null)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnLibelleVide() {
        // Arrange
        Map<String, String> libelles = Map.of("fr-CA", "NAS", "en-CA", " ");

        // Act & Assert
        assertThatThrownBy(() -> new Libelles(libelles)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("libelles", Libelles.INVALIDE));
    }

    @Test
    void doitRefuserUnLibelleTropLong() {
        // Arrange
        Map<String, String> libelles = Map.of("fr-CA", "x".repeat(Libelles.LONGUEUR_MAXIMALE + 1));

        // Act & Assert
        assertThatThrownBy(() -> new Libelles(libelles)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("libelles", Libelles.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 5})
    void doitBornerLesCaracteresVisibles(int nombre) {
        // Act & Assert
        assertThatThrownBy(() -> new CaracteresVisibles(nombre)).isInstanceOf(ValidationEchouee.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"court", "   neuf   "})
    void doitExigerUneJustificationSubstantielle(String texte) {
        // Act & Assert
        assertThatThrownBy(() -> new Justification(texte)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneJustificationTropLongue() {
        // Act & Assert
        assertThatThrownBy(() -> new Justification("j".repeat(Justification.LONGUEUR_MAXIMALE + 1)))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitConserverLaJustificationSansEspacesDeBord() {
        // Act
        Justification justification = new Justification("  Programme SI-SPIN exigé  ");

        // Assert
        assertThat(justification.texte()).isEqualTo("Programme SI-SPIN exigé");
    }

    @Test
    void doitNormaliserUneValeurSaisie() {
        // Arrange
        ValeurSaisie valeur = new ValeurSaisie(" 046-454.286 ");

        // Act
        String normalisee = valeur.normalisee();

        // Assert
        assertThat(normalisee).isEqualTo("046454286");
    }

    @Test
    void doitMettreEnMajusculesUneValeurAlphanumerique() {
        // Act
        String normalisee = new ValeurSaisie("tres 1234 5678").normalisee();

        // Assert
        assertThat(normalisee).isEqualTo("TRES12345678");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" - . "})
    void doitRendreAbsenteUneValeurVide(String brute) {
        // Act
        Optional<ValeurSaisie> valeur = ValeurSaisie.depuis(brute);

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitRendreAbsenteUneValeurTropLongue() {
        // Act
        Optional<ValeurSaisie> valeur = ValeurSaisie.depuis("9".repeat(ValeurSaisie.LONGUEUR_MAXIMALE + 1));

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitRefuserDeConstruireUneValeurInvalide() {
        // Act & Assert
        assertThatThrownBy(() -> new ValeurSaisie("")).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitConstruireUneValeurAcceptable() {
        // Act
        Optional<ValeurSaisie> valeur = ValeurSaisie.depuis("ABC");

        // Assert
        assertThat(valeur).contains(new ValeurSaisie("ABC"));
    }

    @Test
    void doitExigerUneJustificationPourActiverUnTypeDeSensibiliteEleveeSeulement() {
        // Act
        boolean[] exigences = {Sensibilite.FAIBLE.exigeJustificationActivation(),
            Sensibilite.MODEREE.exigeJustificationActivation(), Sensibilite.ELEVEE.exigeJustificationActivation()};

        // Assert
        assertThat(exigences).containsExactly(false, false, true);
    }

    @Test
    void doitCreerUneActivationInactiveSansJustification() {
        // Act
        Activation activation = Activation.inactive();

        // Assert
        assertThat(activation).isEqualTo(new Activation(false, Optional.empty()));
    }
}
