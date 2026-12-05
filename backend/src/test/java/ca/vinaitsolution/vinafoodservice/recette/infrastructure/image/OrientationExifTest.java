package ca.vinaitsolution.vinafoodservice.recette.infrastructure.image;

import ca.vinaitsolution.vinafoodservice.recette.doublure.ImagesEssai;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class OrientationExifTest {

    private static final byte[] SOI = {(byte) 0xFF, (byte) 0xD8};

    private static byte[] jpeg(byte[]... segments) {
        ByteBuffer tampon = ByteBuffer.allocate(2 + Arrays.stream(segments).mapToInt(s -> s.length).sum());
        tampon.put(SOI);
        Arrays.stream(segments).forEach(tampon::put);
        return tampon.array();
    }

    @ParameterizedTest
    @CsvSource({"1, false", "6, false", "8, true", "3, true"})
    void doitLireLOrientationDeclareeDansLesDeuxBoutismes(int attendue, boolean petitBoutiste) {
        // Arrange
        byte[] octets = ImagesEssai.jpegOriente(8, 8, attendue, petitBoutiste);

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(attendue);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9, 0xFFFF})
    void doitTenirPourNormaleUneOrientationHorsDesHuitValeurs(int declaree) {
        // Arrange
        byte[] octets = jpeg(ImagesEssai.segment(0xE1, ImagesEssai.exif(declaree, false)));

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }

    @Test
    void doitSauterLesSegmentsQuiNeSontPasExif() {
        // Arrange
        byte[] app0 = ImagesEssai.segment(0xE0, "JFIF\0".getBytes(StandardCharsets.US_ASCII));
        byte[] xmp = ImagesEssai.segment(0xE1, "http://ns.adobe.com/xap/1.0/\0".getBytes(StandardCharsets.US_ASCII));
        byte[] octets = jpeg(app0, xmp, ImagesEssai.segment(0xE1, ImagesEssai.exif(6, true)));

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(6);
    }

    @Test
    void doitTenirPourNormaleUneImageSansExif() {
        // Arrange
        byte[] octets = ImagesEssai.jpeg(8, 8);

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }

    @Test
    void doitSArreterAuDebutDesDonneesCompressees() {
        // Arrange
        byte[] octets = jpeg(ImagesEssai.segment(0xDA, new byte[4]), ImagesEssai.segment(0xE1, ImagesEssai.exif(6, false)));

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }

    @Test
    void doitSArreterSurUneLongueurDeSegmentIncoherente() {
        // Arrange
        byte[] octets = jpeg(new byte[]{(byte) 0xFF, (byte) 0xE0, 0, 1});

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }

    @Test
    void doitSArreterSurUnOctetQuiNEstPasUnMarqueur() {
        // Arrange
        byte[] octets = jpeg(new byte[]{0x12, 0x34, 0, 8});

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 10, 16, 26})
    void doitTenirPourNormalUnExifTronque(int longueur) {
        // Arrange
        byte[] octets = jpeg(ImagesEssai.segment(0xE1, Arrays.copyOf(ImagesEssai.exif(6, false), longueur)));

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }

    @Test
    void doitTenirPourNormalUnDecalageDIfdQuiPointeDansLEnTete() {
        // Arrange
        byte[] exif = ImagesEssai.exif(6, false);
        exif[6 + 7] = 4;
        byte[] octets = jpeg(ImagesEssai.segment(0xE1, exif));

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }

    @Test
    void doitTenirPourNormalUnIfdSansEtiquetteDOrientation() {
        // Arrange
        byte[] exif = ImagesEssai.exif(6, false);
        exif[6 + 8 + 2 + 1] = 0x10;
        byte[] octets = jpeg(ImagesEssai.segment(0xE1, exif));

        // Act
        int orientation = OrientationExif.lire(octets);

        // Assert
        assertThat(orientation).isEqualTo(1);
    }
}
