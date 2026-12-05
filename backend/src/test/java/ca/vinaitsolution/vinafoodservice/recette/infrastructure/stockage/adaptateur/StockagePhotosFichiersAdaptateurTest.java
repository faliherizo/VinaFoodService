package ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.doublure.StockagePhotosContrat;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.CleStockage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.catchThrowable;

class StockagePhotosFichiersAdaptateurTest implements StockagePhotosContrat {

    private static final ImageNormalisee IMAGE = new ImageNormalisee(FormatImage.PNG, new byte[]{7}, new DimensionsImage(1, 1));

    @TempDir
    private Path racine;

    private Path dossierTenantVerrouille;

    @Override
    public StockagePhotos stockage() {
        return new StockagePhotosFichiersAdaptateur(racine);
    }

    private static ReferencePhoto reference() {
        return new ReferencePhoto(new RecetteId(UUID.randomUUID()), new PhotoId(UUID.randomUUID()));
    }

    @Test
    void doitRangerLeBinaireSousSaCleSansLaisserDeFichierTemporaire() throws IOException {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = reference();

        // Act
        new StockagePhotosFichiersAdaptateur(racine).deposer(locataire, photo, IMAGE);

        // Assert
        assertThat(noms(racine.resolve(CleStockage.de(locataire, photo)).getParent())).containsExactly(photo.photo().valeur().toString());
    }

    @Test
    void doitRetirerLeFichierTemporaireQuandLeRenommageEchoue() throws IOException {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = reference();
        Path occupe = Files.createDirectories(racine.resolve(CleStockage.de(locataire, photo)));
        Files.createFile(occupe.resolve("occupant"));
        StockagePhotosFichiersAdaptateur stockage = new StockagePhotosFichiersAdaptateur(racine);

        // Act
        Throwable panne = catchThrowable(() -> stockage.deposer(locataire, photo, IMAGE));

        // Assert
        assertThat(panne).isInstanceOf(UncheckedIOException.class);
        assertThat(noms(occupe.getParent())).containsExactly(photo.photo().valeur().toString());
    }

    private static List<String> noms(Path dossier) throws IOException {
        try (var contenu = Files.list(dossier)) {
            return contenu.map(Path::getFileName).map(Path::toString).toList();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"../hors", "photos/../../hors", "", "."})
    void doitRefuserUneCleQuiSortDeLaRacine(String cle) {
        // Arrange
        StockagePhotosFichiersAdaptateur stockage = new StockagePhotosFichiersAdaptateur(racine);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> stockage.chemin(cle)).withMessageContaining("hors de la racine");
    }

    @Test
    void doitSignalerUnDepotImpossible() throws IOException {
        // Arrange
        Path fichier = Files.createFile(racine.resolve("pas-un-dossier"));
        StockagePhotos stockage = new StockagePhotosFichiersAdaptateur(fichier);

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> stockage.deposer(new LocataireId(UUID.randomUUID()),
                reference(), IMAGE));
    }

    @Test
    void doitSignalerUneLectureImpossible() throws IOException {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = dossierALaPlaceDuBinaire(locataire);

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> new StockagePhotosFichiersAdaptateur(racine)
                .lire(locataire, photo));
    }

    @Test
    void doitSignalerUnRetraitImpossible() throws IOException {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = dossierALaPlaceDuBinaire(locataire);

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> new StockagePhotosFichiersAdaptateur(racine)
                .retirer(locataire, photo));
    }

    /** Un dossier non vide occupe le chemin du binaire : il ne se lit ni ne se supprime comme un fichier. */
    private ReferencePhoto dossierALaPlaceDuBinaire(LocataireId locataire) throws IOException {
        ReferencePhoto photo = reference();
        Path dossier = Files.createDirectories(racine.resolve(CleStockage.de(locataire, photo)));
        Files.createFile(dossier.resolve("occupant"));
        return photo;
    }

    @Test
    void doitSignalerUnRetraitDuTenantImpossible() throws IOException {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        StockagePhotos stockage = new StockagePhotosFichiersAdaptateur(racine);
        stockage.deposer(locataire, reference(), IMAGE);
        dossierTenantVerrouille = racine.resolve(CleStockage.prefixe(locataire));
        Files.setPosixFilePermissions(dossierTenantVerrouille, PosixFilePermissions.fromString("r-xr-xr-x"));

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> stockage.retirerTout(locataire));
    }

    /** Rend le dossier verrouillé supprimable, pour que le répertoire temporaire de l'essai soit nettoyé. */
    @AfterEach
    void deverrouiller() throws IOException {
        if (dossierTenantVerrouille != null) {
            Files.setPosixFilePermissions(dossierTenantVerrouille, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
    }
}
