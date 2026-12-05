package ca.vinaitsolution.vinafoodservice.recette.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.AlbumPhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PlafondPhotosAtteint;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuDepose;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

/**
 * Photographies d'une recette (VF-04b, ADR 0117) : format reconnu par ses octets, texte de remplacement obligatoire, dimensions
 * bornées et réduites, image normalisée immuable, admission du fichier déposé, album de 10 au rang suivant.
 */
class PhotosRecetteTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0};
    private static final LocataireId LOCATAIRE = new LocataireId(new UUID(0xF0, 1));
    private static final RecetteId RECETTE = new RecetteId(new UUID(0xF0, 2));
    private static final Acteur CONSEILLERE = new Acteur("conseillere");
    private static final Instant LE = Instant.parse("2026-12-05T14:00:00Z");
    private static final ImageNormalisee IMAGE = new ImageNormalisee(FormatImage.JPEG, new byte[]{1, 2, 3}, new DimensionsImage(800, 600));

    private static PhotoId photoId(int rang) {
        return new PhotoId(new UUID(0xF1, rang));
    }

    private static PhotoRecette photo(int rang) {
        return new PhotoRecette(LOCATAIRE, photoId(rang), RECETTE, new PhotoRecette.Rang(rang), new TexteRemplacement("Photo " + rang),
                new PhotoRecette.Image(FormatImage.PNG, new DimensionsImage(100, 100), 42), Revision.initiale(CONSEILLERE, LE));
    }

    private static AlbumPhotos album(int... rangs) {
        return new AlbumPhotos(LOCATAIRE, RECETTE, IntStream.of(rangs).mapToObj(PhotosRecetteTest::photo).toList());
    }

    static Stream<Arguments> signatures() {
        return Stream.of(Arguments.of(JPEG, Optional.of(FormatImage.JPEG)), Arguments.of(PNG, Optional.of(FormatImage.PNG)),
                Arguments.of("GIF89a".getBytes(java.nio.charset.StandardCharsets.US_ASCII), Optional.empty()),
                Arguments.of(new byte[]{(byte) 0xFF, (byte) 0xD8}, Optional.empty()));
    }

    @ParameterizedTest
    @MethodSource("signatures")
    void doitReconnaitreLeFormatParSesSeulsOctets(byte[] octets, Optional<FormatImage> attendu) {
        // Act
        Optional<FormatImage> format = FormatImage.detecter(octets);

        // Assert
        assertThat(format).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({"image/png, PNG", "image/jpeg, JPEG", "image/gif, "})
    void doitRetrouverLeFormatDUnTypeMediaEnregistre(String typeMedia, FormatImage attendu) {
        // Act
        Optional<FormatImage> format = FormatImage.duTypeMedia(typeMedia);

        // Assert
        assertThat(format).isEqualTo(Optional.ofNullable(attendu));
        format.ifPresent(retrouve -> assertThat(retrouve.typeMedia()).isEqualTo(typeMedia));
    }

    @Test
    void doitRetirerLesEspacesDeBordDuTexteDeRemplacement() {
        // Act
        TexteRemplacement texte = new TexteRemplacement("  Sauté dressé sur riz  ");

        // Assert
        assertThat(texte.valeur()).isEqualTo("Sauté dressé sur riz");
    }

    @Test
    void doitAdmettreUnTexteDeRemplacementDe250Caracteres() {
        // Act
        TexteRemplacement texte = new TexteRemplacement("a".repeat(250));

        // Assert
        assertThat(texte.valeur()).hasSize(250);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "ligne\ncachée"})
    void doitRefuserUnTexteDeRemplacementAbsentVideOuAvecUnCaractereDeControle(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new TexteRemplacement(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("texteRemplacement", "recette.photo.texte-invalide"));
    }

    @Test
    void doitRefuserUnTexteDeRemplacementDe251Caracteres() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new TexteRemplacement("a".repeat(251)));
    }

    @ParameterizedTest
    @CsvSource({"10000, 4000, true", "4000, 10000, true", "10001, 10, false", "10, 10001, false", "8000, 5001, false"})
    void doitBornerLesDimensionsAvantDecodage(int largeur, int hauteur, boolean admissible) {
        // Act
        boolean estAdmissible = new DimensionsImage(largeur, hauteur).estAdmissible();

        // Assert
        assertThat(estAdmissible).isEqualTo(admissible);
    }

    @ParameterizedTest
    @CsvSource({"0, 10", "10, 0"})
    void doitRefuserUneImageSansPixel(int largeur, int hauteur) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DimensionsImage(largeur, hauteur));
    }

    @ParameterizedTest
    @CsvSource({"4096, 3072, 2048, 1536", "3000, 6000, 1024, 2048", "2048, 100, 2048, 100", "20000, 1, 2048, 1"})
    void doitReduireAuPlusGrandCoteEnGardantLesProportions(int largeur, int hauteur, int largeurAttendue, int hauteurAttendue) {
        // Act
        DimensionsImage reduites = new DimensionsImage(largeur, hauteur).reduites(2048);

        // Assert
        assertThat(reduites).isEqualTo(new DimensionsImage(largeurAttendue, hauteurAttendue));
    }

    @Test
    void doitEchangerLargeurEtHauteurDUneImageTournee() {
        // Act
        DimensionsImage tournees = new DimensionsImage(800, 600).tournees();

        // Assert
        assertThat(tournees).isEqualTo(new DimensionsImage(600, 800));
    }

    @Test
    void doitCopierLesOctetsDeLImageNormaliseeALEntreeEtALaSortie() {
        // Arrange
        byte[] octets = {1, 2, 3};
        ImageNormalisee image = new ImageNormalisee(FormatImage.PNG, octets, new DimensionsImage(1, 1));
        octets[0] = 9;

        // Act
        image.octets()[1] = 9;

        // Assert
        assertThat(image.octets()).containsExactly(1, 2, 3);
        assertThat(image.taille()).isEqualTo(3);
    }

    @Test
    void doitComparerDeuxImagesNormaliseesParLeurContenu() {
        // Act
        ImageNormalisee meme = new ImageNormalisee(FormatImage.JPEG, new byte[]{1, 2, 3}, new DimensionsImage(800, 600));

        // Assert
        assertThat(meme).isEqualTo(IMAGE).hasSameHashCodeAs(IMAGE).hasToString("ImageNormalisee[JPEG, DimensionsImage[largeur=800, "
                + "hauteur=600], 3 octets]");
        assertThat(IMAGE).isNotEqualTo(new ImageNormalisee(FormatImage.PNG, new byte[]{1, 2, 3}, new DimensionsImage(800, 600)))
                .isNotEqualTo(new ImageNormalisee(FormatImage.JPEG, new byte[]{1, 2, 3}, new DimensionsImage(600, 800)))
                .isNotEqualTo(new ImageNormalisee(FormatImage.JPEG, new byte[]{1, 2, 4}, new DimensionsImage(800, 600)))
                .isNotEqualTo("image");
    }

    @Test
    void doitRefuserUneImageNormaliseeVide() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ImageNormalisee(FormatImage.PNG, new byte[0], new DimensionsImage(1, 1)));
    }

    @Test
    void doitRefuserUnRangNul() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PhotoRecette.Rang(0));
    }

    @Test
    void doitRefuserUneImageDePhotographieSansOctet() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PhotoRecette.Image(FormatImage.PNG, new DimensionsImage(1, 1), 0));
    }

    static Stream<ThrowingCallable> absents() {
        PhotoRecette modele = photo(1);
        DimensionsImage un = new DimensionsImage(1, 1);
        return Stream.of(
                () -> new ImageNormalisee(null, new byte[1], un), () -> new ImageNormalisee(FormatImage.PNG, null, un),
                () -> new ImageNormalisee(FormatImage.PNG, new byte[1], null),
                () -> new PhotoRecette.Image(null, un, 1), () -> new PhotoRecette.Image(FormatImage.PNG, null, 1),
                () -> new PhotoRecette(null, modele.id(), RECETTE, modele.rang(), modele.texte(), modele.image(), modele.revision()),
                () -> new PhotoRecette(LOCATAIRE, null, RECETTE, modele.rang(), modele.texte(), modele.image(), modele.revision()),
                () -> new PhotoRecette(LOCATAIRE, modele.id(), null, modele.rang(), modele.texte(), modele.image(), modele.revision()),
                () -> new PhotoRecette(LOCATAIRE, modele.id(), RECETTE, null, modele.texte(), modele.image(), modele.revision()),
                () -> new PhotoRecette(LOCATAIRE, modele.id(), RECETTE, modele.rang(), null, modele.image(), modele.revision()),
                () -> new PhotoRecette(LOCATAIRE, modele.id(), RECETTE, modele.rang(), modele.texte(), null, modele.revision()),
                () -> new PhotoRecette(LOCATAIRE, modele.id(), RECETTE, modele.rang(), modele.texte(), modele.image(), null),
                () -> new AlbumPhotos(null, RECETTE, List.of()), () -> new AlbumPhotos(LOCATAIRE, null, List.of()),
                () -> new PhotoId(null), () -> new ReferencePhoto(null, photoId(1)), () -> new ReferencePhoto(RECETTE, null));
    }

    @ParameterizedTest
    @MethodSource("absents")
    void doitExigerChaqueElement(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    @Test
    void doitAdmettreUnFichierDeposeJpegDe5Mio() {
        // Arrange
        byte[] octets = new byte[ContenuDepose.TAILLE_MAXIMALE];
        System.arraycopy(JPEG, 0, octets, 0, JPEG.length);

        // Act
        FormatImage format = ContenuDepose.admettre(octets);

        // Assert
        assertThat(format).isEqualTo(FormatImage.JPEG);
    }

    @Test
    void doitRefuserUnFichierDeposeVide() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ContenuDepose.admettre(new byte[0]))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("photo", "recette.photo.taille-invalide"));
    }

    @Test
    void doitRefuserUnFichierDeposeDePlusDe5MioSansExaminerSonFormat() {
        // Arrange
        byte[] octets = new byte[ContenuDepose.TAILLE_MAXIMALE + 1];
        System.arraycopy(JPEG, 0, octets, 0, JPEG.length);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ContenuDepose.admettre(octets))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("photo", "recette.photo.taille-invalide"));
    }

    @Test
    void doitRefuserUnFichierDeposeDUnAutreFormat() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ContenuDepose.admettre("<svg/>".getBytes(
                        java.nio.charset.StandardCharsets.UTF_8)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("photo", "recette.photo.format-invalide"));
    }

    @Test
    void doitDonnerLeRangUnALaPremierePhotographie() {
        // Act
        PhotoRecette ajoutee = album().ajouter(photoId(1), new TexteRemplacement("Assiette"), IMAGE, Revision.initiale(CONSEILLERE, LE));

        // Assert
        assertThat(ajoutee.rang()).isEqualTo(new PhotoRecette.Rang(1));
        assertThat(ajoutee.image()).isEqualTo(new PhotoRecette.Image(FormatImage.JPEG, new DimensionsImage(800, 600), 3));
        assertThat(ajoutee.locataire()).isEqualTo(LOCATAIRE);
        assertThat(ajoutee.recette()).isEqualTo(RECETTE);
        assertThat(ajoutee.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitDonnerLeRangQuiSuitLeDernierSansCombleLesVides() {
        // Act
        PhotoRecette ajoutee = album(4, 1).ajouter(photoId(9), new TexteRemplacement("Assiette"), IMAGE, Revision.initiale(CONSEILLERE, LE));

        // Assert
        assertThat(ajoutee.rang().valeur()).isEqualTo(5);
    }

    @Test
    void doitRangerLAlbumParRang() {
        // Act
        AlbumPhotos rangee = album(3, 1, 2);

        // Assert
        assertThat(rangee.photos()).extracting(photo -> photo.rang().valeur()).containsExactly(1, 2, 3);
    }

    @Test
    void doitRefuserUneOnziemePhotographie() {
        // Arrange
        AlbumPhotos plein = album(IntStream.rangeClosed(1, AlbumPhotos.MAXIMUM).toArray());

        // Act & Assert
        assertThatExceptionOfType(PlafondPhotosAtteint.class).isThrownBy(() -> plein.ajouter(photoId(11), new TexteRemplacement("x"),
                IMAGE, Revision.initiale(CONSEILLERE, LE))).satisfies(refus -> assertThat(refus.code()).isEqualTo(
                "recette.photo.plafond-atteint"));
    }

    @Test
    void doitAdmettreUneDixiemePhotographie() {
        // Arrange
        AlbumPhotos neuf = album(IntStream.rangeClosed(1, AlbumPhotos.MAXIMUM - 1).toArray());

        // Act
        PhotoRecette dixieme = neuf.ajouter(photoId(10), new TexteRemplacement("x"), IMAGE, Revision.initiale(CONSEILLERE, LE));

        // Assert
        assertThat(dixieme.rang().valeur()).isEqualTo(10);
    }

    @Test
    void doitTrouverUnePhotographieDeLAlbum() {
        // Act
        PhotoRecette trouvee = album(1, 2).photo(photoId(2));

        // Assert
        assertThat(trouvee.rang().valeur()).isEqualTo(2);
    }

    @Test
    void doitRefuserUnePhotographieAbsenteDeLAlbum() {
        // Act & Assert
        assertThatExceptionOfType(PhotoIntrouvable.class).isThrownBy(() -> album(1).photo(photoId(2)))
                .satisfies(refus -> assertThat(refus.code()).isEqualTo("recette.photo.introuvable"));
    }

    @Test
    void doitModifierLeTexteSurLaVersionLue() {
        // Arrange
        PhotoRecette courante = photo(1);

        // Act
        PhotoRecette modifiee = courante.modifierTexte(new TexteRemplacement("Nouveau"), new Modification(courante.revision().version(),
                new Acteur("chef"), LE.plusSeconds(60)));

        // Assert
        assertThat(modifiee.texte().valeur()).isEqualTo("Nouveau");
        assertThat(modifiee.revision().version().numero()).isEqualTo(1);
        assertThat(modifiee.rang()).isEqualTo(courante.rang());
    }

    @Test
    void doitRefuserUnTexteEcritSurUneVersionDepassee() {
        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> photo(1).modifierTexte(new TexteRemplacement("x"),
                new Modification(new VersionAgregat(7), CONSEILLERE, LE)));
    }

    @Test
    void doitDesignerUnePhotographieDansSaRecette() {
        // Act
        ReferencePhoto reference = new ReferencePhoto(RECETTE, photoId(1));

        // Assert
        assertThat(reference.recette()).isEqualTo(RECETTE);
        assertThat(reference.photo()).isEqualTo(photoId(1));
    }
}
