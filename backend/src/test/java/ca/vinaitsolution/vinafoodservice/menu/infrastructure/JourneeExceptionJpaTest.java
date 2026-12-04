package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.JourneeExceptionJpa;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Égalité des lignes de journée d'exception : la collection de Hibernate est un ensemble, deux lignes ne sont égales que si
 * tenant, jour et journée concordent (sinon un remplacement serait ignoré).
 */
class JourneeExceptionJpaTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID PATES = UUID.randomUUID();
    private static final JourneeExceptionJpa LIGNE = new JourneeExceptionJpa(TENANT, 5, PATES);

    static Stream<Arguments> comparaisons() {
        return Stream.of(
                Arguments.of(new JourneeExceptionJpa(TENANT, 5, PATES), true),
                Arguments.of(new JourneeExceptionJpa(UUID.randomUUID(), 5, PATES), false),
                Arguments.of(new JourneeExceptionJpa(TENANT, 6, PATES), false),
                Arguments.of(new JourneeExceptionJpa(TENANT, 5, UUID.randomUUID()), false),
                Arguments.of("jour 5", false));
    }

    @ParameterizedTest
    @MethodSource("comparaisons")
    void doitComparerTenantJourEtJournee(Object autre, boolean egal) {
        // Act
        boolean estEgal = LIGNE.equals(autre) && LIGNE.hashCode() == autre.hashCode();

        // Assert
        assertThat(estEgal).isEqualTo(egal);
    }
}
