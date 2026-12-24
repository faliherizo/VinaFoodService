package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.PhotosEssai;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Admission d'une photo de non-conformité (VF-91, ADR 0203) : taille, format reconnu, structure lue, métadonnées retirées, empreinte. */
class ContenuPhotoTest {

    private static String code(byte[] octets) {
        try {
            ContenuPhoto.admettre(octets);
        } catch (ValidationEchouee refus) {
            assertThat(refus.erreurs()).singleElement().satisfies(erreur -> assertThat(erreur.champ()).isEqualTo(ContenuPhoto.CHAMP));
            return refus.erreurs().getFirst().code();
        }
        return "admise";
    }

    private static String sha256(byte[] octets) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(octets));
    }

    @Test
    void doitAdmettreUnJpegSansMetadonneeTelQuel() throws Exception {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg();

        // Act
        PhotoAdmise admise = ContenuPhoto.admettre(jpeg);

        // Assert
        assertThat(admise.format()).isEqualTo(FormatPhoto.JPEG);
        assertThat(admise.octets()).isEqualTo(jpeg);
        assertThat(admise.taille()).isEqualTo(jpeg.length);
        assertThat(admise.empreinte()).isEqualTo(sha256(jpeg));
    }

    @Test
    void doitRetirerLesMetadonneesDUnJpegEtGarderLesSegmentsDeLImage() {
        // Arrange
        byte[] app0 = PhotosEssai.segment(0xE0, "JFIF");
        byte[] app14 = PhotosEssai.segment(0xEE, "Adobe");
        byte[] dqt = PhotosEssai.segment(0xDB, new byte[] {0, 1});
        byte[] jpeg = PhotosEssai.jpeg(app0, PhotosEssai.segment(0xE1, "Exif " + PhotosEssai.SECRET), PhotosEssai.segment(0xED, "IPTC A"),
                PhotosEssai.segment(0xE5, "APP5 B"), app14, PhotosEssai.segment(0xEF, "APP15 C"), PhotosEssai.segment(0xFE, "COM D"), dqt);

        // Act
        byte[] nettoyes = ContenuPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(PhotosEssai.contient(nettoyes, PhotosEssai.SECRET)).isFalse();
        assertThat(PhotosEssai.contient(nettoyes, "IPTC A")).isFalse();
        assertThat(PhotosEssai.contient(nettoyes, "APP5 B")).isFalse();
        assertThat(PhotosEssai.contient(nettoyes, "APP15 C")).isFalse();
        assertThat(PhotosEssai.contient(nettoyes, "COM D")).isFalse();
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(app0, app14, dqt));
    }

    @Test
    void doitTronquerCeQuiSuitLaDerniereFinDImage() {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg();
        byte[] avecQueue = PhotosEssai.concatener(jpeg, PhotosEssai.SECRET.getBytes(StandardCharsets.US_ASCII));
        byte[] deuxFins = PhotosEssai.concatener(jpeg, new byte[] {0x44, (byte) 0xFF, (byte) 0xD9, 0x55});

        // Act
        byte[] sansQueue = ContenuPhoto.admettre(avecQueue).octets();
        byte[] jusquALaDerniere = ContenuPhoto.admettre(deuxFins).octets();

        // Assert
        assertThat(sansQueue).isEqualTo(jpeg);
        assertThat(jusquALaDerniere).isEqualTo(Arrays.copyOf(deuxFins, deuxFins.length - 1));
    }

    @Test
    void doitGarderLesMarqueursAutonomesEtSauterLesOctetsDeRemplissage() {
        // Arrange
        byte[] autonomes = {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x01, (byte) 0xFF, (byte) 0xD0, (byte) 0xFF, (byte) 0xD7};
        byte[] jpeg = PhotosEssai.jpeg(autonomes);

        // Act
        byte[] nettoyes = ContenuPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(new byte[] {(byte) 0xFF, 0x01, (byte) 0xFF, (byte) 0xD0, (byte) 0xFF, (byte) 0xD7}));
    }

    @Test
    void doitRefuserUneFinDImageAvantLesDonnees() {
        // Arrange
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xD9};

        // Act
        String code = code(jpeg);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserDesDonneesSansFinDImage() {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg();
        byte[] sansFin = Arrays.copyOf(jpeg, jpeg.length - 2);

        // Act
        String code = code(sansFin);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnOctetQuiNEstPasUnMarqueur() {
        // Arrange
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x02, 0x12, 0x34};

        // Act
        String code = code(jpeg);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"FFD8FF", "FFD8FFDB", "FFD8FFDB00", "FFD8FFDB0001", "FFD8FFDB0005AA", "FFD8FFE00002"})
    void doitRefuserUnJpegTronqueOuMalForme(String hexadecimal) {
        // Arrange
        byte[] jpeg = HexFormat.of().parseHex(hexadecimal);

        // Act
        String code = code(jpeg);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @Test
    void doitAdmettreUnSegmentQuiFinitAuDernierOctetAvantLesDonnees() {
        // Arrange : un segment de longueur minimale (2), sans charge.
        byte[] jpeg = PhotosEssai.jpeg(new byte[] {(byte) 0xFF, (byte) 0xDB, 0x00, 0x02});

        // Act
        String code = code(jpeg);

        // Assert
        assertThat(code).isEqualTo("admise");
    }

    @Test
    void doitAdmettreUnPngSansMetadonneeTelQuel() throws Exception {
        // Arrange
        byte[] png = PhotosEssai.png();

        // Act
        PhotoAdmise admise = ContenuPhoto.admettre(png);

        // Assert
        assertThat(admise.format()).isEqualTo(FormatPhoto.PNG);
        assertThat(admise.octets()).isEqualTo(png);
        assertThat(admise.empreinte()).isEqualTo(sha256(png));
    }

    @Test
    void doitRetirerLesMorceauxDeMetadonneesDUnPngEtCeQuiSuitLaFin() {
        // Arrange
        byte[] physique = PhotosEssai.morceau("pHYs", new byte[] {0, 0, 0, 1, 0, 0, 0, 1, 0});
        byte[] secret = PhotosEssai.SECRET.getBytes(StandardCharsets.US_ASCII);
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(), PhotosEssai.morceau("eXIf", secret), PhotosEssai.morceau("tEXt", "A".getBytes()),
                physique, PhotosEssai.morceau("zTXt", "B".getBytes()), PhotosEssai.morceau("iTXt", "C".getBytes()),
                PhotosEssai.morceau("tIME", new byte[] {7, (byte) 0xEA, 12, 24, 9, 0, 0}), PhotosEssai.idat(), PhotosEssai.iend(), secret);

        // Act
        byte[] nettoyes = ContenuPhoto.admettre(png).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.png(PhotosEssai.ihdr(), physique, PhotosEssai.idat(), PhotosEssai.iend()));
    }

    @Test
    void doitRefuserUnMorceauAuControleFaux() {
        // Arrange
        byte[] png = PhotosEssai.png();
        png[PhotosEssai.SIGNATURE_PNG.length + 8] ^= 0x01;

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnPngQuiNeCommencePasParSonEntete() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.idat(), PhotosEssai.ihdr(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnPngSansDonneesDImage() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnPngTronqueOuAuMorceauTropLong() {
        // Arrange
        byte[] png = PhotosEssai.png();
        byte[] sansFin = Arrays.copyOf(png, png.length - 12);
        byte[] signatureSeule = PhotosEssai.SIGNATURE_PNG.clone();
        byte[] tropLong = PhotosEssai.png(ByteBuffer.allocate(12).putInt(1).put("IHDR".getBytes(StandardCharsets.US_ASCII)).putInt(0)
                .array());
        byte[] demesure = PhotosEssai.png(ByteBuffer.allocate(12).putInt(-1).put("IHDR".getBytes(StandardCharsets.US_ASCII)).putInt(0)
                .array());

        // Act & Assert
        assertThat(code(sansFin)).isEqualTo(ContenuPhoto.ILLISIBLE);
        assertThat(code(signatureSeule)).isEqualTo(ContenuPhoto.ILLISIBLE);
        assertThat(code(tropLong)).isEqualTo(ContenuPhoto.ILLISIBLE);
        assertThat(code(demesure)).isEqualTo(ContenuPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnePhotoVideOuTropGrosseAvantDeLireSonFormat() {
        // Arrange
        byte[] tropGrosse = new byte[ContenuPhoto.TAILLE_MAXIMALE + 1];

        // Act & Assert
        assertThat(code(new byte[0])).isEqualTo(ContenuPhoto.TAILLE_INVALIDE);
        assertThat(code(tropGrosse)).isEqualTo(ContenuPhoto.TAILLE_INVALIDE);
    }

    @Test
    void doitAdmettreUnePhotoDeTailleMaximale() {
        // Arrange : SOI, SOS, données de remplissage, EOI : exactement 5 Mio.
        byte[] tete = PhotosEssai.concatener(new byte[] {(byte) 0xFF, (byte) 0xD8}, PhotosEssai.segment(0xDA, new byte[] {1}));
        byte[] photo = new byte[ContenuPhoto.TAILLE_MAXIMALE];
        System.arraycopy(tete, 0, photo, 0, tete.length);
        photo[photo.length - 2] = (byte) 0xFF;
        photo[photo.length - 1] = (byte) 0xD9;

        // Act
        PhotoAdmise admise = ContenuPhoto.admettre(photo);

        // Assert
        assertThat(admise.taille()).isEqualTo(ContenuPhoto.TAILLE_MAXIMALE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"474946383961", "FFD8", "89504E470D0A1A", "25504446"})
    void doitRefuserUnFormatNonAdmis(String hexadecimal) {
        // Arrange
        byte[] octets = HexFormat.of().parseHex(hexadecimal);

        // Act
        String code = code(octets);

        // Assert
        assertThat(code).isEqualTo(ContenuPhoto.FORMAT_INVALIDE);
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> ContenuPhoto.empreinte("SHA-0", new byte[] {1})).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doitReconnaitreLeFormatParSesOctetsEtSonTypeDeMedia() {
        // Act & Assert
        assertThat(FormatPhoto.detecter(PhotosEssai.png())).contains(FormatPhoto.PNG);
        assertThat(FormatPhoto.detecter(PhotosEssai.jpeg())).contains(FormatPhoto.JPEG);
        assertThat(FormatPhoto.detecter(new byte[] {(byte) 0xFF, (byte) 0xD8})).isEmpty();
        assertThat(FormatPhoto.parTypeMedia("image/png")).isEqualTo(FormatPhoto.PNG);
        assertThat(FormatPhoto.parTypeMedia("image/jpeg")).isEqualTo(FormatPhoto.JPEG);
        assertThat(FormatPhoto.JPEG.typeMedia()).isEqualTo("image/jpeg");
        assertThat(FormatPhoto.PNG.longueurSignature()).isEqualTo(8);
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> FormatPhoto.parTypeMedia("image/gif"));
    }

    @Test
    void doitCopierLesOctetsDUnePhotoAdmise() {
        // Arrange
        byte[] octets = {1, 2, 3};
        PhotoAdmise admise = new PhotoAdmise(FormatPhoto.PNG, octets, "e");

        // Act
        octets[0] = 9;
        byte[] lus = admise.octets();
        lus[1] = 9;

        // Assert
        assertThat(admise.octets()).containsExactly(1, 2, 3);
        assertThatThrownBy(() -> new PhotoAdmise(null, octets, "e")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoAdmise(FormatPhoto.PNG, null, "e")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PhotoAdmise(FormatPhoto.PNG, octets, null)).isInstanceOf(NullPointerException.class);
    }
}
