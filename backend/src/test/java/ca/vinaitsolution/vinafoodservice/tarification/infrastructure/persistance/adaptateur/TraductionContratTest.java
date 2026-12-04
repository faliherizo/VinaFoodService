package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Une erreur d'écriture qui n'est pas une violation d'unicité passe telle quelle (la violation est éprouvée sur PostgreSQL). */
class TraductionContratTest {

    @Test
    void doitLaisserPasserUneErreurQuiNestPasUneViolationDUnicite() {
        // Arrange
        RuntimeException erreur = new IllegalStateException("base indisponible");

        // Act
        RuntimeException traduite = ContratRepositoryAdaptateur.traduire(erreur);

        // Assert
        assertThat(traduite).isSameAs(erreur);
    }
}
