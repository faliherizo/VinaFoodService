package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.PhotosEssai;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Admission d'une photo de non-conformité (VF-91, ADR 0203) : taille, format reconnu, structure lue, dimensions bornées, liste blanche
 * des segments et morceaux, coupure à la première fin d'image, empreinte.
 */
class AdmissionPhotoTest {

    private static final byte[] TEM = {(byte) 0xFF, 0x01};

    private static String code(byte[] octets) {
        try {
            AdmissionPhoto.admettre(octets);
        } catch (ValidationEchouee refus) {
            assertThat(refus.erreurs()).singleElement().satisfies(erreur -> assertThat(erreur.champ()).isEqualTo(AdmissionPhoto.CHAMP));
            return refus.erreurs().getFirst().code();
        }
        return "admise";
    }

    private static String sha256(byte[] octets) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(octets));
    }

    private static byte[] octets(String hexadecimal) {
        return HexFormat.of().parseHex(hexadecimal);
    }

    @Test
    void doitAdmettreUnJpegSansMetadonneeTelQuel() throws Exception {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.sof(640, 480), PhotosEssai.segment(0xDB, new byte[] {0, 1, 2}));

        // Act
        PhotoAdmise admise = AdmissionPhoto.admettre(jpeg);

        // Assert
        assertThat(admise.format()).isEqualTo(FormatPhoto.JPEG);
        assertThat(admise.octets()).isEqualTo(jpeg);
        assertThat(admise.taille()).isEqualTo(jpeg.length);
        assertThat(admise.empreinte()).isEqualTo(sha256(jpeg));
    }

    @Test
    void doitNeGarderDUnJpegQueLesSegmentsDeLImage() {
        // Arrange
        byte[] adobe = {'A', 'd', 'o', 'b', 'e', 0, 100, 0, 0, 0, 0, 1};
        byte[] app14 = PhotosEssai.segment(0xEE, PhotosEssai.concatener(adobe, PhotosEssai.SECRET.getBytes(StandardCharsets.US_ASCII)));
        byte[] dqt = PhotosEssai.segment(0xDB, new byte[] {0, 1});
        byte[] dht = PhotosEssai.segment(0xC4, new byte[] {0, 1});
        byte[] dri = PhotosEssai.segment(0xDD, new byte[] {0, 4});
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.segment(0xE1, "Exif " + PhotosEssai.SECRET), PhotosEssai.segment(0xED, "IPTC A"),
                PhotosEssai.segment(0xE0, "JFXX vignette"), PhotosEssai.segment(0xE2, "MPF B"), app14,
                PhotosEssai.segment(0xEE, "Autre C"), PhotosEssai.segment(0xEE, "Adobe d"), PhotosEssai.segment(0xEF, "APP15 D"),
                PhotosEssai.segment(0xFE, "COM E"),
                PhotosEssai.segment(0xC8, "JPG F"), PhotosEssai.segment(0xF0, "JPG0 G"), dqt, dht, dri);

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(PhotosEssai.segment(0xEE, adobe), dqt, dht, dri));
        assertThat(PhotosEssai.contient(nettoyes, PhotosEssai.SECRET)).isFalse();
    }

    @Test
    void doitRetirerLaVignetteDUnEnteteJfif() {
        // Arrange
        byte[] jfif = PhotosEssai.jfif(4);
        byte[] jpeg = PhotosEssai.jpeg(jfif);

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(jpeg).octets();

        // Assert
        byte[] sansVignette = PhotosEssai.segment(0xE0, Arrays.copyOfRange(jfif, 4, 18));
        sansVignette[16] = 0;
        sansVignette[17] = 0;
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(sansVignette));
        assertThat(PhotosEssai.contient(nettoyes, PhotosEssai.SECRET)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {0x02, 0xB0, 0xD8})
    void doitRetirerUnSegmentReserve(int marqueur) {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.segment(marqueur, PhotosEssai.SECRET));

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(new byte[0]));
    }

    @Test
    void doitRetirerUnApp14TropCourtPourSonIdentifiant() {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.segment(0xEE, "Ad"));

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(new byte[0]));
    }

    @Test
    void doitGarderLesConditionsDuCodageArithmetique() {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.segment(0xCC, new byte[] {0, 1}));

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(jpeg);
    }

    @Test
    void doitRetirerUnEnteteJfifTronque() {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.segment(0xE0, "JFIF\0court"));

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(new byte[0]));
    }

    @Test
    void doitCouperALaPremiereFinDImageEtRetirerLesImagesSecondaires() {
        // Arrange
        // une seconde image (MPF, carte de gain) avec son propre Exif suit la fin de la première.
        byte[] jpeg = PhotosEssai.jpeg();
        byte[] secondaire = PhotosEssai.jpeg(PhotosEssai.segment(0xE1, "Exif " + PhotosEssai.SECRET));
        byte[] avecSecondaire = PhotosEssai.concatener(jpeg, secondaire);

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(avecSecondaire).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(jpeg);
    }

    @Test
    void doitRetirerLesMetadonneesPlaceesEntreLesPassesDUnJpegProgressif() {
        // Arrange
        // trame, passe 1, Exif, nouvelle table, passe 2, fin.
        byte[] trame = PhotosEssai.sof(2, 2);
        byte[] passe = PhotosEssai.segment(0xDA, new byte[] {1, 2, 3});
        byte[] donnees = {0x11, (byte) 0xFF, 0x00, (byte) 0xFF, (byte) 0xD3, 0x22};
        byte[] dht = PhotosEssai.segment(0xC4, new byte[] {0, 1});
        byte[] exif = PhotosEssai.segment(0xE1, "Exif " + PhotosEssai.SECRET);
        byte[] fin = {(byte) 0xFF, (byte) 0xD9};
        byte[] progressif = assembler(new byte[] {(byte) 0xFF, (byte) 0xD8}, trame, passe, donnees, exif, dht, passe, donnees,
                fin);

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(progressif).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(assembler(new byte[] {(byte) 0xFF, (byte) 0xD8}, trame, passe, donnees, dht, passe, donnees,
                fin));
    }

    @Test
    void doitGarderLesMarqueursAutonomesEtSauterLesOctetsDeRemplissage() {
        // Arrange
        byte[] autonomes = {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x01, (byte) 0xFF, (byte) 0xD0, (byte) 0xFF, (byte) 0xD7};
        byte[] jpeg = PhotosEssai.jpeg(autonomes);

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(jpeg).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.jpeg(new byte[] {(byte) 0xFF, 0x01, (byte) 0xFF, (byte) 0xD0, (byte) 0xFF, (byte) 0xD7}));
    }

    @Test
    void doitAdmettreUnSegmentDeLongueurMinimaleEtUnMarqueurAutonomeApresLesDonnees() {
        // Arrange
        byte[] jpeg = assembler(PhotosEssai.jpeg(new byte[] {(byte) 0xFF, (byte) 0xDB, 0x00, 0x02}));
        byte[] avecTem = assembler(Arrays.copyOf(jpeg, jpeg.length - 2), TEM, new byte[] {(byte) 0xFF, (byte) 0xD9});

        // Act
        String code = code(avecTem);

        // Assert
        assertThat(code).isEqualTo("admise");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "FFD8FFD9", "FFD8FF", "FFD8FFDB", "FFD8FFDB00", "FFD8FFDB0001", "FFD8FFDB0005AA", "FFD8FFE00002", "FFD8FFE000021234",
        "FFD8FFDA0003011122", "FFD8FFDA00030111FF", "FFD8FFC00004AABB", "FFD8FFDA0003011122FFD9",
        "FFD8FFDB000300FFDA0003011122FFD9", "FFD8FFC0000B080001000101011100FFDA0003011122"
    })
    void doitRefuserUnJpegTronqueSansDonneesOuMalForme(String hexadecimal) {
        // Arrange
        byte[] jpeg = octets(hexadecimal);

        // Act
        String code = code(jpeg);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @ParameterizedTest
    @CsvSource({"0, 10", "10, 0", "12001, 10", "10, 12001", "8000, 7000"})
    void doitRefuserUnJpegAuxDimensionsDemesurees(int largeur, int hauteur) {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.sof(largeur, hauteur));

        // Act
        String code = code(jpeg);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.DIMENSIONS_INVALIDES);
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "12000, 10", "10, 12000", "7071, 7071"})
    void doitAdmettreUnJpegAuxDimensionsAuxBornes(int largeur, int hauteur) {
        // Arrange
        byte[] jpeg = PhotosEssai.jpeg(PhotosEssai.sof(largeur, hauteur));

        // Act
        String code = code(jpeg);

        // Assert
        assertThat(code).isEqualTo("admise");
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "12000, 10", "10, 12000", "7071, 7071"})
    void doitAdmettreUnPngAuxDimensionsAuxBornes(int largeur, int hauteur) {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(largeur, hauteur), PhotosEssai.idat(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo("admise");
    }

    @Test
    void doitAdmettreUnPngSansMetadonneeTelQuel() throws Exception {
        // Arrange
        byte[] png = PhotosEssai.png();

        // Act
        PhotoAdmise admise = AdmissionPhoto.admettre(png);

        // Assert
        assertThat(admise.format()).isEqualTo(FormatPhoto.PNG);
        assertThat(admise.octets()).isEqualTo(png);
        assertThat(admise.empreinte()).isEqualTo(sha256(png));
    }

    @Test
    void doitNeGarderDUnPngQueLesMorceauxDeLImageEtRienApresLaFin() {
        // Arrange
        byte[] physique = PhotosEssai.morceau("pHYs", new byte[] {0, 0, 0, 1, 0, 0, 0, 1, 0});
        byte[] gamma = PhotosEssai.morceau("gAMA", new byte[] {0, 0, (byte) 0xB1, (byte) 0x8F});
        byte[] secret = PhotosEssai.SECRET.getBytes(StandardCharsets.US_ASCII);
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(), PhotosEssai.morceau("eXIf", secret), PhotosEssai.morceau("tEXt", "A".getBytes()),
                physique, PhotosEssai.morceau("iCCP", "Profil de Jean\0\0x".getBytes(StandardCharsets.ISO_8859_1)), gamma,
                PhotosEssai.morceau("caBX", "C2PA".getBytes()), PhotosEssai.morceau("tIME", new byte[] {7, (byte) 0xEA, 12, 24, 9, 0, 0}),
                PhotosEssai.idat(), PhotosEssai.iend(), secret);

        // Act
        byte[] nettoyes = AdmissionPhoto.admettre(png).octets();

        // Assert
        assertThat(nettoyes).isEqualTo(PhotosEssai.png(PhotosEssai.ihdr(), physique, gamma, PhotosEssai.idat(), PhotosEssai.iend()));
    }

    @Test
    void doitRefuserUnMorceauCritiqueInconnu() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(), PhotosEssai.morceau("ZZZZ", new byte[] {1}), PhotosEssai.idat(),
                PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnMorceauAuControleFaux() {
        // Arrange
        byte[] png = PhotosEssai.png();
        png[PhotosEssai.SIGNATURE_PNG.length + 8] ^= 0x01;

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnPngQuiNeCommencePasParSonEntete() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.idat(), PhotosEssai.ihdr(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnSecondEntetePng() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(), PhotosEssai.ihdr(), PhotosEssai.idat(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnEntetePngTropCourt() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.morceau("IHDR", new byte[] {0, 0, 0, 1}), PhotosEssai.idat(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnEntetePngTropLong() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.morceau("IHDR", Arrays.copyOf(PhotosEssai.ihdr(), 14)), PhotosEssai.idat(),
                PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @Test
    void doitRefuserUnPngAuxDimensionsDemesurees() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(20_000, 1), PhotosEssai.idat(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.DIMENSIONS_INVALIDES);
    }

    @Test
    void doitRefuserUnPngSansDonneesDImage() {
        // Arrange
        byte[] png = PhotosEssai.png(PhotosEssai.ihdr(), PhotosEssai.iend());

        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    static Stream<byte[]> pngTronques() {
        return Stream.of(Arrays.copyOf(PhotosEssai.png(), PhotosEssai.png().length - 12), PhotosEssai.SIGNATURE_PNG.clone(),
                PhotosEssai.png(ByteBuffer.allocate(12).putInt(1).put("IHDR".getBytes(StandardCharsets.US_ASCII)).putInt(0).array()),
                PhotosEssai.png(ByteBuffer.allocate(12).putInt(-1).put("IHDR".getBytes(StandardCharsets.US_ASCII)).putInt(0).array()));
    }

    @ParameterizedTest
    @MethodSource("pngTronques")
    void doitRefuserUnPngTronqueOuAuMorceauTropLong(byte[] png) {
        // Act
        String code = code(png);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.ILLISIBLE);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, AdmissionPhoto.TAILLE_MAXIMALE + 1})
    void doitRefuserUnePhotoVideOuTropGrosseAvantDeLireSonFormat(int taille) {
        // Arrange
        byte[] photo = new byte[taille];

        // Act
        String code = code(photo);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.TAILLE_INVALIDE);
    }

    @Test
    void doitAdmettreUnePhotoDeTailleMaximale() {
        // Arrange
        // SOI, SOF0, SOS, données de remplissage, EOI : exactement 5 Mio.
        byte[] tete = assembler(new byte[] {(byte) 0xFF, (byte) 0xD8}, PhotosEssai.sof(1, 1), PhotosEssai.segment(0xDA, new byte[] {1}));
        byte[] photo = new byte[AdmissionPhoto.TAILLE_MAXIMALE];
        System.arraycopy(tete, 0, photo, 0, tete.length);
        photo[photo.length - 2] = (byte) 0xFF;
        photo[photo.length - 1] = (byte) 0xD9;

        // Act
        PhotoAdmise admise = AdmissionPhoto.admettre(photo);

        // Assert
        assertThat(admise.taille()).isEqualTo(AdmissionPhoto.TAILLE_MAXIMALE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"474946383961", "FFD8", "89504E470D0A1A", "25504446"})
    void doitRefuserUnFormatNonAdmis(String hexadecimal) {
        // Arrange
        byte[] photo = octets(hexadecimal);

        // Act
        String code = code(photo);

        // Assert
        assertThat(code).isEqualTo(AdmissionPhoto.FORMAT_INVALIDE);
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteAbsent() {
        // Arrange
        byte[] photo = {1};

        // Act & Assert
        assertThatThrownBy(() -> AdmissionPhoto.empreinte("SHA-0", photo)).isInstanceOf(IllegalStateException.class);
    }

    static Stream<Arguments> formatsParOctets() {
        return Stream.of(Arguments.of(PhotosEssai.png(), Optional.of(FormatPhoto.PNG)),
                Arguments.of(PhotosEssai.jpeg(), Optional.of(FormatPhoto.JPEG)),
                Arguments.of(new byte[] {(byte) 0xFF, (byte) 0xD8}, Optional.empty()));
    }

    @ParameterizedTest
    @MethodSource("formatsParOctets")
    void doitReconnaitreLeFormatParSesOctets(byte[] photo, Optional<FormatPhoto> attendu) {
        // Act
        Optional<FormatPhoto> format = FormatPhoto.detecter(photo);

        // Assert
        assertThat(format).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({"image/png, PNG", "image/jpeg, JPEG"})
    void doitRetrouverLeFormatParSonTypeDeMedia(String typeMedia, FormatPhoto attendu) {
        // Act
        FormatPhoto format = FormatPhoto.parTypeMedia(typeMedia);

        // Assert
        assertThat(format).isEqualTo(attendu);
        assertThat(format.typeMedia()).isEqualTo(typeMedia);
    }

    @Test
    void doitRefuserUnTypeDeMediaNonAdmis() {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> FormatPhoto.parTypeMedia("image/gif"));
    }

    @Test
    void doitDonnerLaLongueurDeLaSignaturePng() {
        // Act
        int longueur = FormatPhoto.PNG.longueurSignature();

        // Assert
        assertThat(longueur).isEqualTo(8);
    }

    @Test
    void doitCopierLesOctetsRecusParUnePhotoAdmise() {
        // Arrange
        byte[] octets = {1, 2, 3};
        PhotoAdmise admise = new PhotoAdmise(FormatPhoto.PNG, octets, "e");

        // Act
        octets[0] = 9;

        // Assert
        assertThat(admise.octets()).containsExactly(1, 2, 3);
    }

    @Test
    void doitCopierLesOctetsRendusParUnePhotoAdmise() {
        // Arrange
        PhotoAdmise admise = new PhotoAdmise(FormatPhoto.PNG, new byte[] {1, 2, 3}, "e");

        // Act
        admise.octets()[1] = 9;

        // Assert
        assertThat(admise.octets()).containsExactly(1, 2, 3);
    }

    static Stream<ThrowingCallable> photosAdmisesIncompletes() {
        byte[] octets = {1};
        return Stream.of(() -> new PhotoAdmise(null, octets, "e"), () -> new PhotoAdmise(FormatPhoto.PNG, null, "e"),
                () -> new PhotoAdmise(FormatPhoto.PNG, octets, null));
    }

    @ParameterizedTest
    @MethodSource("photosAdmisesIncompletes")
    void doitExigerChaqueAttributDUnePhotoAdmise(ThrowingCallable construction) {
        // Act & Assert
        assertThatThrownBy(construction).isInstanceOf(NullPointerException.class);
    }

    private static byte[] assembler(byte[]... morceaux) {
        int longueur = Arrays.stream(morceaux).mapToInt(morceau -> morceau.length).sum();
        ByteBuffer tampon = ByteBuffer.allocate(longueur);
        Arrays.stream(morceaux).forEach(tampon::put);
        return tampon.array();
    }
}
