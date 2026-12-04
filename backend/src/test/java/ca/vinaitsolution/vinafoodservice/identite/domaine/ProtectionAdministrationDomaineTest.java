package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Second facteur exigé pour les fonctions administratives du tenant (ENF-10, ADR 0111). */
class ProtectionAdministrationDomaineTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final ProtectionAdministration EXIGEE = new ProtectionAdministration(TENANT, true, new PreuveSecondFacteur("c1"));

    @Test
    void doitNeRienExigerParDefaut() {
        // Act
        ProtectionAdministration protection = ProtectionAdministration.parDefaut(TENANT);

        // Assert
        assertThat(protection.secondFacteurExige()).isFalse();
        assertThat(protection.preuve()).isEqualTo(PreuveSecondFacteur.PAR_DEFAUT);
        assertThat(protection.permet("identite.administrer", Set.of())).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"identite.administrer,true", "menu.administrer,true", "identite.lire,false", "administrer.lire,false"})
    void doitReconnaitreUneFonctionAdministrative(String permission, boolean attendu) {
        // Act
        boolean administrative = ProtectionAdministration.estAdministrative(permission);

        // Assert
        assertThat(administrative).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({"otp,true", "mfa,true", "c1,true", "pwd,false", "c2,false"})
    void doitReconnaitreLaPreuveDuSecondFacteur(String preuve, boolean attendu) {
        // Act
        boolean prouvee = EXIGEE.estProuvee(List.of("pwd", preuve));

        // Assert
        assertThat(prouvee).isEqualTo(attendu);
    }

    @Test
    void doitRetenirLaFonctionAdministrativeDUneSessionSansPreuve() {
        // Act
        boolean permis = EXIGEE.permet("identite.administrer", Set.of("pwd"));

        // Assert
        assertThat(permis).isFalse();
        assertThat(EXIGEE.permet("identite.lire", Set.of("pwd"))).isTrue();
        assertThat(EXIGEE.permet("identite.administrer", Set.of("pwd", "c1"))).isTrue();
    }

    static Stream<ThrowingCallable> partiesAbsentes() {
        return Stream.of(() -> new ProtectionAdministration(null, false, PreuveSecondFacteur.PAR_DEFAUT),
                () -> new ProtectionAdministration(TENANT, false, null));
    }

    @ParameterizedTest
    @MethodSource("partiesAbsentes")
    void doitExigerLeTenantEtLaPreuve(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
