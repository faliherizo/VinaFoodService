package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Rendu toujours possible d'une donnée saisie (ADR 0028) : caractère absent de la police remplacé, contrôles et blancs ramenés à
 * une espace ; mot plus large que la ligne coupé en morceaux ; erreur de lecture de la police jamais avalée.
 */
class PolicesEtCoupurePdfTest {

    private static final PDType1Font HELVETICA = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font HELVETICA_GRAS = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    @Test
    void doitRemplacerUnCaractereAbsentDeLaPoliceEtRamenerLesBlancsAUneEspace() {
        // Arrange
        PolicesPdf polices = new PolicesPdf(HELVETICA, HELVETICA_GRAS);

        // Act
        String affichable = polices.affichable("  Note\t\u0007 du 3 nov.  中 ");

        // Assert
        assertThat(affichable).isEqualTo("Note du 3 nov. " + PolicesPdf.REMPLACEMENT);
    }

    @Test
    void doitRemplacerUnCaractereQueLaSeulePoliceGrasseNeSaitPasRendre() {
        // Arrange
        PolicesPdf polices = new PolicesPdf(HELVETICA, new PDType1Font(Standard14Fonts.FontName.ZAPF_DINGBATS));

        // Act
        String affichable = polices.affichable("A");

        // Assert
        assertThat(affichable).isEqualTo(PolicesPdf.REMPLACEMENT);
    }

    @Test
    void doitSignalerUneLargeurIllisibleParLaPolice() {
        // Arrange
        PDType1Font illisible = new PDType1Font(Standard14Fonts.FontName.HELVETICA) {
            @Override
            public float getStringWidth(String texte) throws IOException {
                throw new IOException("police illisible");
            }
        };
        PolicesPdf polices = new PolicesPdf(illisible, HELVETICA_GRAS);

        // Act & Assert
        assertThatThrownBy(() -> polices.largeur("A", false, 10)).isInstanceOf(UncheckedIOException.class);
    }

    @Test
    void doitCouperEnMorceauxUnMotPlusLargeQueLaLigne() {
        // Act
        List<String> lignes = Coupure.lignes("ok ABCDEFGHI fin", 3, texte -> texte.length());

        // Assert
        assertThat(lignes).containsExactly("ok", "ABC", "DEF", "GHI", "fin");
    }
}
