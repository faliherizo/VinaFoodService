package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.adaptateur;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Une erreur de persistance qui n'est pas une violation d'unicité remonte telle quelle (500 journalisé), jamais déguisée en 409. */
class TraductionViolationsTest {

    @Test
    void doitLaisserPasserUneErreurQuiNEstPasUneViolationDUnicite() {
        // Arrange
        RuntimeException panne = new IllegalStateException("connexion perdue");

        // Act
        RuntimeException traduite = DenreeRepositoryAdaptateur.traduire(panne);

        // Assert
        assertThat(traduite).isSameAs(panne);
    }
}
