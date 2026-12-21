package ca.vinaitsolution.vinafoodservice.production.application.port;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Fenêtre de lecture publiée par la production (VF-24, VF-39) : les repas exclus sont bornés, jamais tronqués en silence. */
class FenetreProductionPublieeTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);
    private static final UUID SITE = UUID.randomUUID();

    private static Set<ProductionPubliee.RepasExclu> exclus(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> new ProductionPubliee.RepasExclu(SITE, JOUR, new UUID(0, rang)))
                .collect(Collectors.toSet());
    }

    private static ProductionPubliee.Fenetre fenetre(Set<ProductionPubliee.RepasExclu> exclus) {
        return new ProductionPubliee.Fenetre(Set.of(SITE), JOUR, JOUR, exclus);
    }

    @Test
    void doitAdmettreLesRepasExclusJusquALaBorne() {
        // Arrange
        Set<ProductionPubliee.RepasExclu> exclus = exclus(ProductionPubliee.EXCLUS_MAX);

        // Act
        ProductionPubliee.Fenetre fenetre = fenetre(exclus);

        // Assert
        assertThat(fenetre.exclus()).hasSize(ProductionPubliee.EXCLUS_MAX);
    }

    @Test
    void doitRefuserUnRepasExcluDePlusQueLaBorne() {
        // Arrange
        Set<ProductionPubliee.RepasExclu> exclus = exclus(ProductionPubliee.EXCLUS_MAX + 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> fenetre(exclus)).withMessageContaining("20000")
                .withMessageContaining("20001");
    }
}
