package ca.vinaitsolution.vinafoodservice.recette.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.application.port.TraitementImage;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.image.adaptateur.TraitementImageAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.proprietes.ProprietesPhotos;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.adaptateur.StockagePhotosFichiersAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.stockage.adaptateur.StockagePhotosObjetAdaptateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ServiceClientConfiguration;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Le stockage des photographies est une donnée de configuration (ADR 0117). */
class ConfigurationPhotosRecetteTest {

    private static final ProprietesPhotos.Traitement TRAITEMENT = new ProprietesPhotos.Traitement(2, Duration.ofSeconds(2));

    @TempDir
    private Path repertoire;

    private final ConfigurationPhotosRecette configuration = new ConfigurationPhotosRecette();

    @Test
    void doitRetenirLesFichiersSousLeRepertoireConfigure() {
        // Arrange
        ProprietesPhotos proprietes = new ProprietesPhotos(ProprietesPhotos.Stockage.FICHIERS, repertoire,
                new ProprietesPhotos.Objet("", "ca-central-1", ""), TRAITEMENT);

        // Act
        StockagePhotos stockage = configuration.stockagePhotos(proprietes);

        // Assert
        assertThat(stockage).isInstanceOf(StockagePhotosFichiersAdaptateur.class);
    }

    @Test
    void doitRetenirLeSeauQuandLeStockageObjetEstConfigure() {
        // Arrange
        ProprietesPhotos proprietes = new ProprietesPhotos(ProprietesPhotos.Stockage.OBJET, repertoire,
                new ProprietesPhotos.Objet("documents-essai", "ca-central-1", " "), TRAITEMENT);

        // Act
        StockagePhotos stockage = configuration.stockagePhotos(proprietes);

        // Assert
        assertThat(stockage).isInstanceOf(StockagePhotosObjetAdaptateur.class);
    }

    @ParameterizedTest
    @CsvSource(value = {"' ', ca-central-1, ''", "http://localhost:9000, ca-central-1, http://localhost:9000"}, emptyValue = "")
    void doitConstruireLeClientDeLaRegionEtDuPointDAccesConfigures(String pointAcces, String region, String attendu) {
        // Arrange
        ProprietesPhotos.Objet objet = new ProprietesPhotos.Objet("photos", region, pointAcces);

        // Act
        S3ServiceClientConfiguration client = configurationDuClient(objet);

        // Assert
        assertThat(client.region()).isEqualTo(Region.CA_CENTRAL_1);
        assertThat(client.endpointOverride()).isEqualTo(Optional.of(attendu).filter(adresse -> !adresse.isEmpty()).map(URI::create));
    }

    private static S3ServiceClientConfiguration configurationDuClient(ProprietesPhotos.Objet objet) {
        try (S3Client client = ConfigurationPhotosRecette.clientS3(objet)) {
            return client.serviceClientConfiguration();
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void doitTenirUnPointDAccesVideOuAbsentPourNonDeclare(String pointAcces) {
        // Arrange
        ProprietesPhotos.Objet objet = new ProprietesPhotos.Objet("photos", "ca-central-1", pointAcces);

        // Act
        Optional<URI> declare = objet.pointAccesDeclare();

        // Assert
        assertThat(declare).isEmpty();
    }

    @Test
    void doitBornerLesTraitementsDImageSelonLaConfiguration() {
        // Arrange
        ProprietesPhotos proprietes = new ProprietesPhotos(ProprietesPhotos.Stockage.FICHIERS, repertoire,
                new ProprietesPhotos.Objet("", "ca-central-1", ""), TRAITEMENT);

        // Act
        TraitementImage traitement = configuration.traitementImage(proprietes);

        // Assert
        assertThat(traitement).isInstanceOf(TraitementImageAdaptateur.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void doitArreterLeDemarrageDuStockageObjetSansSeau(String seau) {
        // Arrange
        ProprietesPhotos.Objet objet = new ProprietesPhotos.Objet(seau, "ca-central-1", "");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotos(ProprietesPhotos.Stockage.OBJET, repertoire, objet,
                TRAITEMENT)).withMessageContaining("seau");
    }

    @Test
    void doitArreterLeDemarrageDuStockageObjetSansObjet() {
        // Arrange
        ProprietesPhotos.Stockage objet = ProprietesPhotos.Stockage.OBJET;

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotos(objet, repertoire, null, TRAITEMENT));
    }

    @ParameterizedTest
    @MethodSource("traitementsInvalides")
    void doitRefuserUnTraitementSansPermisOuSansAttente(int simultanes, Duration attente) {
        // Arrange
        int demandes = simultanes;

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotos.Traitement(demandes, attente));
    }

    static Stream<Arguments> traitementsInvalides() {
        return Stream.of(Arguments.of(0, Duration.ofSeconds(1)),
                Arguments.of(1, null),
                Arguments.of(1, Duration.ofSeconds(-1)));
    }
}
