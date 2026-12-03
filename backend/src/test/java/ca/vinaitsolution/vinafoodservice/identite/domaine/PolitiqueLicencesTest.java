package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlafondLicencesAtteint;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueLicences;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Licences nommées (MT-10 b, règle 5) : un utilisateur actif de plus n'est admis que sous le plafond. */
class PolitiqueLicencesTest {

    @Test
    void doitAdmettreSousLePlafond() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> PolitiqueLicences.verifierPlace(Optional.of(3), 2));
    }

    @Test
    void doitAdmettreSansPlafond() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> PolitiqueLicences.verifierPlace(Optional.empty(), 5_000));
    }

    @Test
    void doitRefuserAuPlafond() {
        // Act & Assert
        assertThatExceptionOfType(PlafondLicencesAtteint.class).isThrownBy(() -> PolitiqueLicences.verifierPlace(Optional.of(3), 3));
    }
}
