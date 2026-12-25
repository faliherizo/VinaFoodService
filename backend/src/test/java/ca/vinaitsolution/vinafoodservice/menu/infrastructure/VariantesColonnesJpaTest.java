package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.VariantesColonnesJpa;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Colonnes parallèles des variantes servies (VF-89) : une substitution par position (recette, rang, denrée) ; des colonnes de
 * longueurs différentes ne décrivent aucune variante et sont refusées plutôt que tronquées.
 */
class VariantesColonnesJpaTest {

    static Stream<ThrowingCallable> desalignees() {
        UUID recette = UUID.randomUUID();
        UUID denree = UUID.randomUUID();
        return Stream.of(() -> new VariantesColonnesJpa(List.of(recette), List.of(), List.of(denree)),
                () -> new VariantesColonnesJpa(List.of(recette), List.of(1), List.of()));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("desalignees")
    void doitRefuserDesColonnesDeLongueursDifferentes(ThrowingCallable construction) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(construction);
    }
}
