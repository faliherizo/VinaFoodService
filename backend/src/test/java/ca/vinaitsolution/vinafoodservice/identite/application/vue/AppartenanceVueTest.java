package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Période d'appartenance {@code [debut, fin)} : début inclus, fin exclue, sans fin si elle est en cours (ADR 0201). */
class AppartenanceVueTest {

    private static final LocalDate DEBUT = LocalDate.of(2026, 3, 1);

    @ParameterizedTest
    @CsvSource({
        "2026-02-28, 2026-03-10, false",
        "2026-03-01, 2026-03-10, true",
        "2026-03-09, 2026-03-10, true",
        "2026-03-10, 2026-03-10, false",
        "2026-02-28,           , false",
        "2030-01-01,           , true"
    })
    void doitCouvrirLeJourDuDebutInclusALaFinExclue(LocalDate jour, LocalDate fin, boolean attendu) {
        // Arrange
        AppartenanceVue periode = new AppartenanceVue(true, Optional.empty(), DEBUT, Optional.ofNullable(fin));

        // Act
        boolean couvre = periode.couvre(jour);

        // Assert
        assertThat(couvre).isEqualTo(attendu);
    }
}
