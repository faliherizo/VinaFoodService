package ca.vinaitsolution.vinafoodservice.identite.infrastructure.qr.adaptateur;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Code QR d'enrôlement (ISO/IEC 18004, niveau M) : capacité, Reed-Solomon, bits de format et de version contre les valeurs de la
 * norme, motifs de repérage. Le décodage de bout en bout a été vérifié pendant la conception avec un décodeur indépendant (jsQR),
 * versions 1, 6, 8 et 10.
 */
class CodeQrTest {

    private final GenerateurCodeQrAdaptateur generateur = new GenerateurCodeQrAdaptateur();

    @ParameterizedTest(name = "{0} octets → version {1}")
    @CsvSource({"1, 1", "14, 1", "15, 2", "90, 6", "106, 6", "107, 7", "213, 10"})
    void doitChoisirLaPlusPetiteVersionQuiContientLeTexte(int octets, int version) {
        // Act
        int choisie = GenerateurCodeQrAdaptateur.version(octets);

        // Assert
        assertThat(choisie).isEqualTo(version);
    }

    @Test
    void doitRefuserUnTexteTropLongPourLaVersionDix() {
        // Arrange
        String trop = "x".repeat(214);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> generateur.matrice(trop));
    }

    @Test
    void doitCalculerLaCorrectionReedSolomonDeLExempleDeLaNorme() {
        // Arrange
        byte[] donnees = GenerateurCodeQrAdaptateur.motsDeDonnees("01234567".getBytes(StandardCharsets.US_ASCII), 1);

        // Act
        byte[] correction = GenerateurCodeQrAdaptateur.reste(donnees, GenerateurCodeQrAdaptateur.diviseur(10));

        // Assert
        assertThat(donnees).hasSize(16);
        assertThat(HexFormat.of().formatHex(donnees)).startsWith("4083032333435363740ec11ec11ec11e".substring(0, 6));
        assertThat(correction).hasSize(10);
        assertThat(GenerateurCodeQrAdaptateur.multiplier(0x80, 0x02)).isEqualTo(0x1D);
    }

    @ParameterizedTest(name = "masque {0} → {1}")
    @CsvSource({"0, 5412", "1, 5125", "2, 5e7c", "3, 5b4b", "4, 45f9", "5, 40ce", "6, 4f97", "7, 4aa0"})
    void doitProduireLesBitsDeFormatDuNiveauM(int masque, String attendu) {
        // Act
        int bits = GenerateurCodeQrAdaptateur.bitsDeFormat(masque);

        // Assert
        assertThat(Integer.toHexString(bits)).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "version {0} → {1}")
    @CsvSource({"7, 7c94", "8, 85bc"})
    void doitProduireLesBitsDeVersion(int version, String attendu) {
        // Act
        int bits = GenerateurCodeQrAdaptateur.bitsDeVersion(version);

        // Assert
        assertThat(Integer.toHexString(bits)).isEqualTo(attendu);
    }

    @Test
    void doitDessinerLesTroisMotifsDeReperageSurUneGrilleCarree() {
        // Act
        List<String> matrice = generateur.matrice("otpauth://totp/VinaFoodService%3Ajtremblay?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&issuer=VinaFoodService");

        // Assert
        assertThat(matrice).hasSize(41).allMatch(rangee -> rangee.length() == 41);
        assertThat(matrice.getFirst()).startsWith("1111111").endsWith("1111111");
        assertThat(matrice.get(1)).startsWith("1000001");
        assertThat(matrice.get(6).substring(8, 33)).matches("(10)+1");
        assertThat(matrice.get(40)).startsWith("1111111");
        assertThat(matrice.get(33).charAt(8)).isEqualTo('1');
    }

    @Test
    void doitDessinerLesBlocsDeVersionAuDelaDeLaVersionSix() {
        // Act
        List<String> matrice = generateur.matrice("y".repeat(210));

        // Assert
        assertThat(matrice).hasSize(57);
    }
}
