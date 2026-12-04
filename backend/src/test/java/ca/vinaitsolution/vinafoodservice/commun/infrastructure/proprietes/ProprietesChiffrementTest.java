package ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Clés maîtresses de la plateforme : 32 octets en Base64, sinon le démarrage est refusé en nommant la propriété fautive. */
class ProprietesChiffrementTest {

    private static final String MAITRESSE = cle("cle-maitresse-de-test-32-octets!");
    private static final String EMPREINTE = cle("cle-empreinte-de-test-32-octets!");

    @Test
    void doitRendreLesOctetsDesDeuxCles() {
        // Act
        ProprietesChiffrement proprietes = new ProprietesChiffrement(MAITRESSE, EMPREINTE);

        // Assert
        assertThat(proprietes.octetsCleMaitresse()).asString(StandardCharsets.US_ASCII).isEqualTo("cle-maitresse-de-test-32-octets!");
        assertThat(proprietes.octetsCleEmpreinte()).asString(StandardCharsets.US_ASCII).isEqualTo("cle-empreinte-de-test-32-octets!");
    }

    @Test
    void doitRefuserUneCleMaitresseAbsente() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesChiffrement(null, EMPREINTE))
                .withMessageStartingWith("vinafood.chiffrement.cle-maitresse");
    }

    @Test
    void doitRefuserUneCleDEmpreinteTropCourte() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesChiffrement(MAITRESSE, cle("courte")))
                .withMessageStartingWith("vinafood.chiffrement.cle-empreinte");
    }

    private static String cle(String texte) {
        return Base64.getEncoder().encodeToString(texte.getBytes(StandardCharsets.US_ASCII));
    }
}
