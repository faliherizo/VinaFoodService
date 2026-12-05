package ca.vinaitsolution.vinafoodservice.recette.infrastructure.image.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.application.port.TraitementImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.doublure.ImagesEssai;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.Semaphore;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

class TraitementImageAdaptateurTest {

    private final TraitementImage traitement = new TraitementImageAdaptateur(1, Duration.ofSeconds(1));

    @AfterEach
    void effacerLInterruption() {
        Thread.interrupted();
    }

    @Test
    void doitRefuserEn503QuandLesTraitementsSimultanesSontEpuises() {
        // Arrange
        TraitementImage sature = new TraitementImageAdaptateur(new Semaphore(0), Duration.ofMillis(1));

        // Act
        Throwable refus = catchThrowable(() -> sature.normaliser(ImagesEssai.png(4, 4), FormatImage.PNG));

        // Assert
        assertThat(refus).isInstanceOf(CapaciteDepassee.class).hasMessageContaining(TraitementImageAdaptateur.SATUREE);
    }

    @Test
    void doitRefuserSansAttendreUnFilInterrompuEtGarderSonInterruption() {
        // Arrange
        TraitementImage traitementLibre = new TraitementImageAdaptateur(new Semaphore(1), Duration.ofSeconds(5));
        Thread.currentThread().interrupt();

        // Act
        Throwable refus = catchThrowable(() -> traitementLibre.normaliser(ImagesEssai.png(4, 4), FormatImage.PNG));

        // Assert
        assertThat(refus).isInstanceOf(CapaciteDepassee.class);
        assertThat(Thread.currentThread().isInterrupted()).isTrue();
    }

    @Test
    void doitRendreLePermisMemeQuandLImageEstRefusee() {
        // Arrange
        Semaphore permis = new Semaphore(1);
        TraitementImage unSeul = new TraitementImageAdaptateur(permis, Duration.ofMillis(1));

        // Act
        catchThrowable(() -> unSeul.normaliser("pas une image".getBytes(StandardCharsets.UTF_8), FormatImage.PNG));

        // Assert
        assertThat(permis.availablePermits()).isEqualTo(1);
    }

    private static BufferedImage decodee(ImageNormalisee image) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(image.octets()));
    }

    private static boolean rouge(BufferedImage image, int x, int y) {
        Color couleur = new Color(image.getRGB(x, y), true);
        return couleur.getRed() > 200 && couleur.getBlue() < 60;
    }

    private static boolean contient(byte[] octets, String texte) {
        return new String(octets, StandardCharsets.ISO_8859_1).contains(texte);
    }

    @Test
    void doitReencoderUnJpegSansAucuneMetadonnee() throws IOException {
        // Arrange
        byte[] depose = ImagesEssai.jpegOriente(80, 40, 1, false);

        // Act
        ImageNormalisee image = traitement.normaliser(depose, FormatImage.JPEG);

        // Assert
        assertThat(image.format()).isEqualTo(FormatImage.JPEG);
        assertThat(image.dimensions()).isEqualTo(new DimensionsImage(80, 40));
        assertThat(contient(image.octets(), "Exif")).isFalse();
        assertThat(contient(image.octets(), ImagesEssai.SECRET)).isFalse();
        assertThat(rouge(decodee(image), 2, 2)).isTrue();
        assertThat(rouge(decodee(image), 70, 30)).isFalse();
    }

    /** Coin rouge de l'image affichée, d'après la position du coin supérieur gauche enregistré (80 × 40 ; 40 × 80 si tournée). */
    @ParameterizedTest
    @CsvSource({"2, 77, 2", "3, 77, 37", "4, 2, 37", "5, 2, 2", "6, 37, 2", "7, 37, 77", "8, 2, 77"})
    void doitRedresserUneImageSelonSonOrientationExif(int orientation, int x, int y) throws IOException {
        // Arrange
        byte[] depose = ImagesEssai.jpegOriente(80, 40, orientation, orientation % 2 == 0);
        DimensionsImage attendues = orientation >= 5 ? new DimensionsImage(40, 80) : new DimensionsImage(80, 40);

        // Act
        ImageNormalisee image = traitement.normaliser(depose, FormatImage.JPEG);

        // Assert
        assertThat(image.dimensions()).isEqualTo(attendues);
        assertThat(rouge(decodee(image), x, y)).isTrue();
        assertThat(rouge(decodee(image), attendues.largeur() / 2, attendues.hauteur() / 2)).isFalse();
    }

    @Test
    void doitConserverLaTransparenceDUnPng() throws IOException {
        // Arrange
        BufferedImage source = ImagesEssai.marquee(20, 20, BufferedImage.TYPE_INT_ARGB);
        source.setRGB(19, 19, 0);

        // Act
        ImageNormalisee image = traitement.normaliser(ImagesEssai.encoder(source, "png"), FormatImage.PNG);

        // Assert
        BufferedImage relue = decodee(image);
        assertThat(image.format()).isEqualTo(FormatImage.PNG);
        assertThat(new Color(relue.getRGB(19, 19), true).getAlpha()).isZero();
        assertThat(new Color(relue.getRGB(10, 10), true).getAlpha()).isEqualTo(255);
    }

    @Test
    void doitReduireUneGrandeImageAuCoteMaximal() throws IOException {
        // Arrange
        byte[] depose = ImagesEssai.png(5000, 1250);

        // Act
        ImageNormalisee image = traitement.normaliser(depose, FormatImage.PNG);

        // Assert
        assertThat(image.dimensions()).isEqualTo(new DimensionsImage(TraitementImage.COTE_MAXIMAL, 512));
        assertThat(decodee(image).getWidth()).isEqualTo(TraitementImage.COTE_MAXIMAL);
        assertThat(rouge(decodee(image), 10, 10)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"10001, 10", "8000, 6000"})
    void doitRefuserDesDimensionsAnnonceesTropGrandesSansDecoder(int largeur, int hauteur) {
        // Arrange
        byte[] depose = ImagesEssai.pngAnnonce(largeur, hauteur);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> traitement.normaliser(depose, FormatImage.PNG))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("photo", DimensionsImage.INVALIDES)));
    }

    static Stream<Arguments> illisibles() {
        return Stream.of(Arguments.of(Arrays.copyOf(ImagesEssai.jpeg(200, 200), 40), FormatImage.JPEG),
                Arguments.of(ImagesEssai.pngAnnonce(10, 10), FormatImage.PNG));
    }

    @ParameterizedTest
    @MethodSource("illisibles")
    void doitRefuserUneImageIllisible(byte[] depose, FormatImage format) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> traitement.normaliser(depose, format))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("photo", TraitementImage.ILLISIBLE)));
    }
}
