package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Une erreur de persistance qui n'est pas une violation d'unicité remonte telle quelle (500 journalisé), jamais déguisée en 409. */
class TraductionRecetteTest {

    @Test
    void doitLaisserPasserUneErreurQuiNEstPasUneViolationDUnicite() {
        // Arrange
        RuntimeException panne = new IllegalStateException("connexion perdue");

        // Act
        RuntimeException traduite = RecetteRepositoryAdaptateur.traduire(panne);

        // Assert
        assertThat(traduite).isSameAs(panne);
    }

    @Test
    void doitRendreLeMotifDeLaRechercheNormaliseEtEchappe() {
        // Act
        String motif = RecetteLectureAdaptateur.motif("  Pâté   100%_ok! ");

        // Assert
        assertThat(motif).isEqualTo("%pâté 100!%!_ok!!%");
    }
}
