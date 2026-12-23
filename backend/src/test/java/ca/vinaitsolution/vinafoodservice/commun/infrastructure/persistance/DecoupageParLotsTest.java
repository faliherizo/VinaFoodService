package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Découpage d'une liste {@code IN} en lots (VF-87) : distincts, dans l'ordre, sans perte. */
class DecoupageParLotsTest {

    @Test
    void doitDecouperEnLotsDeMilleAuPlus() {
        // Arrange
        List<Integer> elements = IntStream.range(0, 2_001).boxed().toList();

        // Act
        List<List<Integer>> lots = DecoupageParLots.lots(elements);

        // Assert
        assertThat(lots).extracting(List::size).containsExactly(1_000, 1_000, 1);
        assertThat(lots.stream().flatMap(List::stream).toList()).isEqualTo(elements);
    }

    @Test
    void doitRendreUnSeulLotQuandLaCollectionTientDansUnLot() {
        // Arrange
        List<Integer> elements = IntStream.range(0, DecoupageParLots.TAILLE).boxed().toList();

        // Act
        List<List<Integer>> lots = DecoupageParLots.lots(elements);

        // Assert
        assertThat(lots).singleElement().isEqualTo(elements);
    }

    @Test
    void doitRetirerLesDoublonsEnGardantLOrdreDIteration() {
        // Arrange
        List<String> elements = List.of("c", "a", "c", "b", "a", "d");

        // Act
        List<List<String>> lots = DecoupageParLots.lots(elements, 2);

        // Assert
        assertThat(lots).containsExactly(List.of("c", "a"), List.of("b", "d"));
    }

    @Test
    void doitNeRendreAucunLotPourUneCollectionVide() {
        // Act
        List<List<String>> lots = DecoupageParLots.lots(new ArrayList<String>());

        // Assert
        assertThat(lots).isEmpty();
    }

    @Test
    void doitRefuserUneTailleNonPositive() {
        // Arrange
        List<String> elements = List.of("a");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> DecoupageParLots.lots(elements, 0)).withMessageContaining("0");
    }

    @Test
    void doitAccepterUneTailleDeUn() {
        // Act
        List<List<String>> lots = DecoupageParLots.lots(List.of("a", "b"), 1);

        // Assert
        assertThat(lots).containsExactly(List.of("a"), List.of("b"));
    }

    @Test
    void doitOrdonnerLesUuidCommePostgresqlEnOctetsNonSignes() {
        // Arrange
        UUID petit = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID bitDePoidsFort = UUID.fromString("80000000-0000-0000-0000-000000000000");
        UUID secondeMoitie = UUID.fromString("00000000-0000-0000-8000-000000000000");
        List<UUID> uuids = new ArrayList<>(List.of(bitDePoidsFort, secondeMoitie, petit));

        // Act
        uuids.sort(DecoupageParLots.ORDRE_UUID);

        // Assert
        assertThat(uuids).containsExactly(petit, secondeMoitie, bitDePoidsFort);
        assertThat(bitDePoidsFort.compareTo(petit)).as("l'ordre naturel de UUID diffère").isNegative();
    }
}
