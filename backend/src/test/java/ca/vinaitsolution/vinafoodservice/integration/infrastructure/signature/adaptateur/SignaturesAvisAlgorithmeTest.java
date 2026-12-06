package ca.vinaitsolution.vinafoodservice.integration.infrastructure.signature.adaptateur;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Un algorithme de signature indisponible est une panne de la plateforme, jamais un avis tenu pour authentique. */
class SignaturesAvisAlgorithmeTest {

    @Test
    void doitSignalerUnAlgorithmeIndisponible() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> SignaturesAvisAdaptateur.signer("HmacInexistant", "secret", "1", new byte[0]))
                .withMessage("HmacInexistant indisponible");
    }
}
