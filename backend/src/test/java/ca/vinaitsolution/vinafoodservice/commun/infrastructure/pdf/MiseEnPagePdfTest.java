package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Mise en page d'un rapport tabulaire (ADR 0028) : invariants du document, répartition des largeurs dans la page. */
class MiseEnPagePdfTest {

    private static final GrilleColonnes.Mesures UN_POINT_PAR_CARACTERE = new GrilleColonnes.Mesures(String::length, String::length, 2);

    @Test
    void doitRefuserUnDocumentSansColonne() {
        // Act & Assert
        assertThatThrownBy(() -> new DocumentPdf("Titre", "fr-CA", List.of(), List.of(), List.of(), "{0}/{1}"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUneLigneQuiNeComptePasUneCelluleParColonne() {
        // Act & Assert
        assertThatThrownBy(() -> new DocumentPdf("Titre", "fr-CA", List.of(), List.of("A", "B"), List.of(List.of("1")), "{0}/{1}"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("2 cellules");
    }

    @Test
    void doitExigerTitreLangueEtPagination() {
        // Arrange
        List<Runnable> constructions = List.of(() -> new DocumentPdf(null, "fr-CA", List.of(), List.of("A"), List.of(), "p"),
                () -> new DocumentPdf("T", null, List.of(), List.of("A"), List.of(), "p"),
                () -> new DocumentPdf("T", "fr-CA", List.of(), List.of("A"), List.of(), null));

        // Act
        long refusees = constructions.stream().filter(MiseEnPagePdfTest::estRefusee).count();

        // Assert
        assertThat(refusees).isEqualTo(3);
    }

    private static boolean estRefusee(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (NullPointerException attendue) {
            return true;
        }
    }

    @Test
    void doitEtirerLesColonnesSouhaiteesQuandToutTient() {
        // Act
        double[] largeurs = GrilleColonnes.largeurs(List.of("Règle", "Total"), List.of(List.of("Durée", "3")), UN_POINT_PAR_CARACTERE, 100);

        // Assert
        assertThat(largeurs).containsExactly(50.0, 50.0);
    }

    @Test
    void doitReduireProportionnellementQuandMemeLesMinimumsDebordent() {
        // Act
        double[] largeurs = GrilleColonnes.repartir(new double[] {60, 140}, new double[] {80, 200}, 100);

        // Assert
        assertThat(largeurs).containsExactly(30.0, 70.0);
    }

    @Test
    void doitRepartirLeResteSelonLeBesoinAuDelaDesMinimums() {
        // Act
        double[] largeurs = GrilleColonnes.repartir(new double[] {20, 20}, new double[] {40, 100}, 80);

        // Assert
        assertThat(largeurs).containsExactly(28.0, 52.0);
    }

    @Test
    void doitBornerLeBesoinDUnMotEtDUnContenuTropLongs() {
        // Arrange
        String mot = "x".repeat(500);

        // Act
        double[] largeurs = GrilleColonnes.largeurs(List.of("A"), List.of(List.of(mot + " " + mot)), UN_POINT_PAR_CARACTERE, 1000);

        // Assert
        assertThat(largeurs).containsExactly(1000.0);
    }

    @Test
    void doitMesurerUneColonneSansLigneParSonEntete() {
        // Act
        double[] largeurs = GrilleColonnes.largeurs(List.of("Long en-tête", "B"), List.of(), UN_POINT_PAR_CARACTERE, 400);

        // Assert
        assertThat(largeurs[0]).isGreaterThan(largeurs[1]);
    }
}
