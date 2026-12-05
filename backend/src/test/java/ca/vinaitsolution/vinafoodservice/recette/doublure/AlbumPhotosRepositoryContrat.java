package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PhotosLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.AlbumPhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.PhotoRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.AlbumPhotosRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat de l'album des photographies et de sa lecture, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface AlbumPhotosRepositoryContrat {

    Acteur CONSEILLERE = new Acteur("conseillere-essai");
    Instant LE = Instant.parse("2026-12-05T14:00:00Z").truncatedTo(ChronoUnit.MICROS);
    ImageNormalisee IMAGE = new ImageNormalisee(FormatImage.JPEG, new byte[]{1, 2, 3}, new DimensionsImage(800, 600));

    AlbumPhotosRepository albums();

    PhotosLecture lecture();

    /** Une recette du tenant, que la photographie peut illustrer. */
    RecetteId recetteExistante(LocataireId locataire);

    private PhotoRecette ajoutee(LocataireId locataire, RecetteId recette, String texte) {
        PhotoRecette photo = albums().album(locataire, recette).ajouter(new PhotoId(UUID.randomUUID()), new TexteRemplacement(texte), IMAGE,
                Revision.initiale(CONSEILLERE, LE));
        albums().ajouter(photo);
        return photo;
    }

    @Test
    default void doitRelireLaPhotographieTelleQuAjoutee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = recetteExistante(locataire);
        PhotoRecette photo = ajoutee(locataire, recette, "Assiette dressée");

        // Act
        AlbumPhotos album = albums().album(locataire, recette);

        // Assert
        assertThat(album.photos()).usingRecursiveFieldByFieldElementComparator().containsExactly(photo);
    }

    @Test
    default void doitRefuserUnSecondAjoutAuMemeRang() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = recetteExistante(locataire);
        AlbumPhotos lu = albums().album(locataire, recette);
        albums().ajouter(lu.ajouter(new PhotoId(UUID.randomUUID()), new TexteRemplacement("Première"), IMAGE,
                Revision.initiale(CONSEILLERE, LE)));
        PhotoRecette concurrente = lu.ajouter(new PhotoId(UUID.randomUUID()), new TexteRemplacement("Concurrente"), IMAGE,
                Revision.initiale(CONSEILLERE, LE));

        // Act
        Throwable refus = catchThrowable(() -> albums().ajouter(concurrente));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(albums().album(locataire, recette).photos()).extracting(PhotoRecette::texte)
                .containsExactly(new TexteRemplacement("Première"));
    }

    @Test
    default void doitEcrireLeTexteSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PhotoRecette photo = ajoutee(locataire, recetteExistante(locataire), "Avant");
        PhotoRecette modifiee = photo.modifierTexte(new TexteRemplacement("Après"), new Modification(VersionAgregat.INITIALE,
                new Acteur("chef-essai"), LE.plusSeconds(60)));

        // Act
        albums().mettreAJour(modifiee, VersionAgregat.INITIALE);

        // Assert
        PhotoRecette relue = albums().album(locataire, photo.recette()).photo(photo.id());
        assertThat(relue.texte().valeur()).isEqualTo("Après");
        assertThat(relue.revision()).isEqualTo(modifiee.revision());
    }

    @Test
    default void doitRefuserUnTexteEcritSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PhotoRecette photo = ajoutee(locataire, recetteExistante(locataire), "Avant");
        albums().mettreAJour(photo.modifierTexte(new TexteRemplacement("Première"), new Modification(VersionAgregat.INITIALE,
                CONSEILLERE, LE.plusSeconds(60))), VersionAgregat.INITIALE);
        PhotoRecette perimee = photo.modifierTexte(new TexteRemplacement("Seconde"), new Modification(VersionAgregat.INITIALE,
                CONSEILLERE, LE.plusSeconds(120)));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> albums().mettreAJour(perimee, VersionAgregat.INITIALE))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains(CONSEILLERE.sujet()));
    }

    @Test
    default void doitRetirerLaSeulePhotographieDesignee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = recetteExistante(locataire);
        PhotoRecette premiere = ajoutee(locataire, recette, "Première");
        PhotoRecette seconde = ajoutee(locataire, recette, "Seconde");

        // Act
        albums().retirer(premiere);

        // Assert
        assertThat(albums().album(locataire, recette).photos()).extracting(PhotoRecette::id).containsExactly(seconde.id());
        assertThat(seconde.rang().valeur()).isEqualTo(2);
    }

    @Test
    default void doitLireLesPhotographiesParRang() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = recetteExistante(locataire);
        PhotoRecette premiere = ajoutee(locataire, recette, "Première");
        ajoutee(locataire, recette, "Seconde");

        // Act
        var photos = lecture().photos(locataire, recette);

        // Assert
        assertThat(photos).get().asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST).extracting("texteRemplacement")
                .containsExactly("Première", "Seconde");
        assertThat(lecture().photo(locataire, new ReferencePhoto(recette, premiere.id()))).get()
                .isEqualTo(new PhotoVue(premiere.id().valeur(), 1, "Première", "image/jpeg", new PhotoVue.Dimensions(800, 600), 3, 0));
    }

    @Test
    default void doitLireUnAlbumVidePourUneRecetteSansPhotographie() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = recetteExistante(locataire);

        // Act
        Optional<List<PhotoVue>> photos = lecture().photos(locataire, recette);

        // Assert
        assertThat(photos).contains(List.of());
    }

    @Test
    default void doitNeRienLirePourUneRecetteInconnue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PhotoRecette photo = ajoutee(locataire, recetteExistante(locataire), "Assiette");

        // Act
        Optional<PhotoVue> lue = lecture().photo(locataire, new ReferencePhoto(new RecetteId(UUID.randomUUID()), photo.id()));

        // Assert
        assertThat(lue).isEmpty();
        assertThat(lecture().photos(locataire, new RecetteId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitNeRienLireDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = recetteExistante(locataire);
        PhotoRecette photo = ajoutee(locataire, recette, "Assiette");
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        Optional<PhotoVue> lue = lecture().photo(autre, new ReferencePhoto(recette, photo.id()));

        // Assert
        assertThat(lue).isEmpty();
        assertThat(lecture().photos(autre, recette)).isEmpty();
        assertThat(albums().album(autre, recette).photos()).isEmpty();
    }
}
