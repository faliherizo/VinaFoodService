package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Valeurs du provisionnement SCIM et de la protection de l'administration (ENF-08 à ENF-10, ADR 0111). */
class ProvisionnementValeursTest {

    private static final String SECRET = "A".repeat(42) + "_";

    static Stream<Arguments> valeursInvalides() {
        return Stream.of(
                Arguments.of((ThrowingCallable) () -> new NomGroupe(null), "displayName"),
                Arguments.of((ThrowingCallable) () -> new NomGroupe("  "), "displayName"),
                Arguments.of((ThrowingCallable) () -> new NomGroupe("x".repeat(257)), "displayName"),
                Arguments.of((ThrowingCallable) () -> new NomUtilisateurScim(null), "userName"),
                Arguments.of((ThrowingCallable) () -> new NomUtilisateurScim("deux mots"), "userName"),
                Arguments.of((ThrowingCallable) () -> new IdentifiantExterneScim(null), "externalId"),
                Arguments.of((ThrowingCallable) () -> new IdentifiantExterneScim("x".repeat(201)),
                        "externalId"),
                Arguments.of((ThrowingCallable) () -> new PreuveSecondFacteur(null), "preuve"),
                Arguments.of((ThrowingCallable) () -> new PreuveSecondFacteur("c 1"), "preuve"));
    }

    @ParameterizedTest
    @MethodSource("valeursInvalides")
    void doitRefuserUneValeurInvalideSurSonChamp(ThrowingCallable creation, String champ) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(creation)
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly(champ));
    }

    @Test
    void doitRetirerLesEspacesDuNomDeGroupe() {
        // Act
        NomGroupe nom = new NomGroupe("  Cuisiniers  ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Cuisiniers");
    }

    @ParameterizedTest
    @ValueSource(strings = {"scim", "SCIM"})
    void doitReserverLeSujetDuClientScim(String sujet) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SujetUtilisateur(sujet));
    }

    @Test
    void doitGarderLeNomDUtilisateurTelQuel() {
        // Act
        NomUtilisateurScim nom = new NomUtilisateurScim("jtremblay@exemple.test");

        // Assert
        assertThat(nom.valeur()).isEqualTo("jtremblay@exemple.test");
    }

    @Test
    void doitAdmettreUnIdentifiantExterneBienForme() {
        // Act
        IdentifiantExterneScim externe = new IdentifiantExterneScim("3f1c-oid");

        // Assert
        assertThat(externe.valeur()).isEqualTo("3f1c-oid");
    }

    @ParameterizedTest
    @ValueSource(strings = {"pwd", "PIN", "kba", "sms", "tel", "hwk", "swk", "fpt", "face"})
    void doitRefuserUneMethodeQuiNeProuveQuUnFacteur(String methode) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PreuveSecondFacteur(methode))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::code)
                        .containsExactly("identite.protection.preuve-facteur-unique"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mfa", "mca", "otp", "c1", "urn:exemple:acr:fort"})
    void doitAdmettreUneMethodeOuUnContexteMultifacteur(String preuve) {
        // Act
        PreuveSecondFacteur admise = new PreuveSecondFacteur(preuve);

        // Assert
        assertThat(admise.valeur()).isEqualTo(preuve);
    }

    @Test
    void doitAdmettreUnePreuveBienFormeeEtAttendreMfaParDefaut() {
        // Act
        PreuveSecondFacteur preuve = new PreuveSecondFacteur("c1");

        // Assert
        assertThat(preuve.valeur()).isEqualTo("c1");
        assertThat(PreuveSecondFacteur.PAR_DEFAUT.valeur()).isEqualTo("mfa");
    }

    @Test
    void doitExigerUnIdentifiantDeGroupe() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new GroupeProvisionneId(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"court", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA+", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    void doitRefuserUnSecretMalForme(String valeur) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SecretScim(valeur));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"court", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA+"})
    void doitNeRienLireDUnSecretPresenteMalForme(String valeur) {
        // Act
        Optional<SecretScim> lu = SecretScim.lire(valeur);

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    void doitLireUnSecretBienFormeSansJamaisLAfficher() {
        // Act
        Optional<SecretScim> secret = SecretScim.lire(SECRET);

        // Assert
        assertThat(secret).map(SecretScim::valeur).contains(SECRET);
        assertThat(secret.orElseThrow()).hasToString("SecretScim[***]");
    }

    @Test
    void doitReconnaitreLeSecretDOuVientLEmpreinte() {
        // Arrange
        EmpreinteJetonScim empreinte = EmpreinteJetonScim.de(new SecretScim(SECRET));

        // Act
        boolean correspond = empreinte.correspond(new SecretScim(SECRET));

        // Assert
        assertThat(correspond).isTrue();
        assertThat(empreinte.valeur()).hasSize(64).doesNotContain(SECRET);
        assertThat(empreinte.correspond(new SecretScim("B".repeat(43)))).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ABCDEF", "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdeG"})
    void doitRefuserUneEmpreinteMalFormee(String valeur) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EmpreinteJetonScim(valeur));
    }

    @Test
    void doitExigerUnSecretPourComparer() {
        // Arrange
        EmpreinteJetonScim empreinte = EmpreinteJetonScim.de(new SecretScim(SECRET));

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> empreinte.correspond(null));
    }

    @Test
    void doitSignalerUnAlgorithmeDeCondensationAbsentCommeUneErreurDePlateforme() {
        // Act & Assert
        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> EmpreinteJetonScim.condenser("SHA-inexistant", new SecretScim(SECRET)));
    }
}
