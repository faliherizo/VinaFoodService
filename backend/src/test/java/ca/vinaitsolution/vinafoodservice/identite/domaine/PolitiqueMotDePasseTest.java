package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RegleMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** DV-4.6, EF-32 : chaque règle non respectée est nommée, une à une. */
class PolitiqueMotDePasseTest {

    private static final SujetUtilisateur IDENTIFIANT = new SujetUtilisateur("jtremblay");
    private static final PolitiqueMotDePasse POLITIQUE = PolitiqueMotDePasse.parDefaut();

    static Stream<Arguments> motsDePasseNonConformes() {
        return Stream.of(
                Arguments.of("Ab1!", List.of(RegleMotDePasse.LONGUEUR_MINIMALE)),
                Arguments.of("abcdefg1!", List.of(RegleMotDePasse.MAJUSCULE)),
                Arguments.of("ABCDEFG1!", List.of(RegleMotDePasse.MINUSCULE)),
                Arguments.of("Abcdefgh!", List.of(RegleMotDePasse.CHIFFRE)),
                Arguments.of("Abcdefgh1", List.of(RegleMotDePasse.CARACTERE_SPECIAL)),
                Arguments.of("xJTremblay1!", List.of(RegleMotDePasse.IDENTIFIANT)),
                Arguments.of("Aa1!" + "a".repeat(125), List.of(RegleMotDePasse.LONGUEUR_MAXIMALE)),
                Arguments.of("abc", List.of(RegleMotDePasse.LONGUEUR_MINIMALE, RegleMotDePasse.MAJUSCULE, RegleMotDePasse.CHIFFRE,
                        RegleMotDePasse.CARACTERE_SPECIAL)));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @MethodSource("motsDePasseNonConformes")
    void doitNommerChaqueRegleNonRespectee(String saisi, List<RegleMotDePasse> attendues) {
        // Act
        List<RegleMotDePasse> regles = POLITIQUE.reglesNonRespectees(new MotDePasse(saisi), IDENTIFIANT);

        // Assert
        assertThat(regles).containsExactlyElementsOf(attendues);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Hôpital-2026", "Mot de passe 9", "Été2026€€€€"})
    void doitAccepterUnMotDePasseConforme(String saisi) {
        // Act
        List<RegleMotDePasse> regles = POLITIQUE.reglesNonRespectees(new MotDePasse(saisi), IDENTIFIANT);

        // Assert
        assertThat(regles).isEmpty();
    }

    @Test
    void doitIgnorerUnIdentifiantTropCourtPourEtreSignificatif() {
        // Act
        List<RegleMotDePasse> regles = POLITIQUE.reglesNonRespectees(new MotDePasse("Jo-2026-abc"), new SujetUtilisateur("jo"));

        // Assert
        assertThat(regles).isEmpty();
    }

    @Test
    void doitAppliquerLaLongueurMinimaleDuTenant() {
        // Arrange
        PolitiqueMotDePasse douze = new PolitiqueMotDePasse(12);

        // Act
        List<RegleMotDePasse> regles = douze.reglesNonRespectees(new MotDePasse("Hopital-26!"), IDENTIFIANT);

        // Assert
        assertThat(regles).containsExactly(RegleMotDePasse.LONGUEUR_MINIMALE);
    }

    @Test
    void doitRefuserEnNommantLesReglesSurLeChampMotDePasse() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> POLITIQUE.verifier(new MotDePasse("abcdefgh1"), IDENTIFIANT))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("motDePasse", "identite.mot-de-passe.majuscule"),
                        new ErreurChamp("motDePasse", "identite.mot-de-passe.caractere-special")));
    }

    @Test
    void doitLaisserPasserUnMotDePasseConforme() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> POLITIQUE.verifier(new MotDePasse("Hopital-2026"), IDENTIFIANT));
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 129})
    void doitRefuserUneLongueurMinimaleHorsBornes(int longueur) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PolitiqueMotDePasse(longueur));
    }
}
