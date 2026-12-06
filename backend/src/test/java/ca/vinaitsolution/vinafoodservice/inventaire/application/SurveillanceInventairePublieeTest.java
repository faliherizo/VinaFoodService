package ca.vinaitsolution.vinafoodservice.inventaire.application;

import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurveillanceInventairePubliee;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Sélection bornée des positions surveillées (VF-14) : au plus 6 000 denrées suivies par lecture. */
class SurveillanceInventairePublieeTest {

    @Test
    void doitRefuserUneSelectionDeTropDeDenrees() {
        // Arrange
        Set<UUID> denrees = Stream.generate(UUID::randomUUID).limit(SurveillanceInventairePubliee.Selection.DENREES_MAX + 1L)
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> new SurveillanceInventairePubliee.Selection(denrees, Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("au plus 6000");
    }
}
