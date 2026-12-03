package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeInvitation;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur.GenerateurInvitationAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Codes d'invitation imprévisibles et leur empreinte, seule conservée (ADR 0036). */
class GenerateurInvitationAdaptateurTest {

    private final GenerateurInvitationAdaptateur generateur = new GenerateurInvitationAdaptateur(GenerateurInvitationAdaptateur.SHA_256);

    @Test
    void doitRendreUnCodeDifferentAChaqueFois() {
        // Act
        Set<String> codes = Set.of(generateur.nouveau().reveler(), generateur.nouveau().reveler());

        // Assert
        assertThat(codes).hasSize(2).allMatch(code -> code.length() == 43);
    }

    @Test
    void doitRendreUneEmpreinteStableQuiTaitLeCode() {
        // Arrange
        CodeInvitation code = new CodeInvitation("A".repeat(43));

        // Act
        String empreinte = generateur.empreinte(code);

        // Assert
        assertThat(empreinte).hasSize(64).isEqualTo(generateur.empreinte(new CodeInvitation("A".repeat(43)))).doesNotContain("AAAA");
    }

    @Test
    void doitSignalerUnAlgorithmeIndisponible() {
        // Arrange
        GenerateurInvitationAdaptateur inconnu = new GenerateurInvitationAdaptateur("SHA-999");
        CodeInvitation code = new CodeInvitation("A".repeat(43));

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnu.empreinte(code));
    }
}
