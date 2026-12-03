package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Délai d'inactivité du tenant (B.8.3, ST-25) : de 5 à 480 minutes, 30 par défaut. */
class ParametresSessionDomaineTest {

    @ParameterizedTest
    @ValueSource(ints = {5, 30, 480})
    void doitAdmettreUnDelaiDansLesBornes(int minutes) {
        // Act
        DelaiInactivite delai = DelaiInactivite.saisi(minutes);

        // Assert
        assertThat(delai.minutes()).isEqualTo(minutes);
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 481, 0, -1})
    void doitRefuserUnDelaiHorsBornes(int minutes) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DelaiInactivite(minutes));
    }

    @Test
    void doitRefuserUnDelaiAbsent() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DelaiInactivite.saisi(null));
    }

    @Test
    void doitProposerTrenteMinutesParDefaut() {
        // Act
        ParametresSession parametres = ParametresSession.parDefaut(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(parametres.inactivite().minutes()).isEqualTo(30);
    }

    static Stream<ThrowingCallable> partiesAbsentes() {
        return Stream.of(() -> new ParametresSession(null, DelaiInactivite.DEFAUT),
                () -> new ParametresSession(new LocataireId(UUID.randomUUID()), null));
    }

    @ParameterizedTest
    @MethodSource("partiesAbsentes")
    void doitExigerChaquePartie(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
