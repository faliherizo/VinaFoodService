package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Empreinte d'une pièce jointe (VF-41, ADR 0169) : SHA-256 en hexadécimal, algorithme absent refusé explicitement (VF-68). */
class EmpreintePieceJointeTest {

    private static final byte[] ABC = "abc".getBytes(StandardCharsets.US_ASCII);

    @Test
    void doitCalculerLEmpreinteSha256EnHexadecimalMinuscule() {
        // Act
        String empreinte = ContenuPieceJointe.empreinte(ABC);

        // Assert
        assertThat(empreinte).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void doitRefuserUnAlgorithmeQueLaPlateformeNeFournitPas() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ContenuPieceJointe.empreinte("ALGORITHME-INCONNU", ABC))
                .withCauseInstanceOf(NoSuchAlgorithmException.class);
    }
}
