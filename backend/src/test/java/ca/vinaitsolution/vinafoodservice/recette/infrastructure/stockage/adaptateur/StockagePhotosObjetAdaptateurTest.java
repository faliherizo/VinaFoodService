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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.S3Error;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat du stockage contre un serveur compatible S3 réel (MinIO). L'image {@code minio/minio} n'étant plus publiée, on emploie
 * sa reconstruction Chainguard, de même interface, épinglée par condensé (seule l'étiquette « latest » est publiée).
 */
@Tag("integration")
class StockagePhotosObjetAdaptateurTest implements StockagePhotosContrat {

    private static final String SEAU = "photos-essai";
    private static final MinIOContainer MINIO = new MinIOContainer(DockerImageName.parse(
            "cgr.dev/chainguard/minio@sha256:7cba7a29c46ea160cf4680fec4071732fb46837c2ef403bd322cd8ed8a7c2589")
            .asCompatibleSubstituteFor("minio/minio"));
    private static S3Client client;

    @BeforeAll
    static void demarrer() {
        MINIO.start();
        client = S3Client.builder().endpointOverride(URI.create(MINIO.getS3URL())).forcePathStyle(true).region(Region.CA_CENTRAL_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(MINIO.getUserName(), MINIO.getPassword())))
                .httpClient(UrlConnectionHttpClient.create()).build();
        client.createBucket(creation -> creation.bucket(SEAU));
    }

    @AfterAll
    static void arreter() {
        client.close();
        MINIO.stop();
    }

    @Override
    public StockagePhotos stockage() {
        return new StockagePhotosObjetAdaptateur(client, SEAU);
    }

    @Test
    void doitDeposerSousSaCleAvecLeTypeDeLImage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = new ReferencePhoto(new RecetteId(UUID.randomUUID()), new PhotoId(UUID.randomUUID()));

        // Act
        stockage().deposer(locataire, photo, new ImageNormalisee(FormatImage.JPEG, new byte[]{1}, new DimensionsImage(1, 1)));

        // Assert
        assertThat(client.headObject(tete -> tete.bucket(SEAU).key(CleStockage.de(locataire, photo))).contentType())
                .isEqualTo("image/jpeg");
    }

    @Test
    void doitRetirerUnTenantDePlusDeMilleBinairesParLots() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RecetteId recette = new RecetteId(UUID.randomUUID());
        ImageNormalisee image = new ImageNormalisee(FormatImage.PNG, new byte[]{1}, new DimensionsImage(1, 1));
        IntStream.range(0, 1_005).parallel().forEach(rang -> stockage().deposer(locataire,
                new ReferencePhoto(recette, new PhotoId(UUID.randomUUID())), image));

        // Act
        stockage().retirerTout(locataire);

        // Assert
        assertThat(client.listObjectsV2(liste -> liste.bucket(SEAU).prefix(CleStockage.prefixe(locataire))).keyCount()).isZero();
    }

    @Test
    void doitEchouerQuandLeSeauRefuseDesClesDUneSuppressionGroupee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        stockage().deposer(locataire, new ReferencePhoto(new RecetteId(UUID.randomUUID()), new PhotoId(UUID.randomUUID())),
                new ImageNormalisee(FormatImage.PNG, new byte[]{1}, new DimensionsImage(1, 1)));
        StockagePhotos refusant = new StockagePhotosObjetAdaptateur(clientRefusantLesSuppressions(), SEAU);

        // Act
        Throwable refus = catchThrowable(() -> refusant.retirerTout(locataire));

        // Assert
        assertThat(refus).isInstanceOf(S3Exception.class).hasMessageContaining("1 photographies non retirées")
                .hasMessageContaining("AccessDenied");
        assertThat(client.listObjectsV2(liste -> liste.bucket(SEAU).prefix(CleStockage.prefixe(locataire))).keyCount()).isEqualTo(1);
    }

    /** Client réel, sauf la suppression groupée : elle répond 200 en refusant chaque clé, comme S3 sous une politique restrictive. */
    private static S3Client clientRefusantLesSuppressions() {
        return (S3Client) Proxy.newProxyInstance(S3Client.class.getClassLoader(), new Class<?>[]{S3Client.class},
                (mandataire, methode, arguments) -> "deleteObjects".equals(methode.getName())
                        ? DeleteObjectsResponse.builder().errors(S3Error.builder().key("photos/refusee").code("AccessDenied").build()).build()
                        : deleguer(methode, arguments));
    }

    private static Object deleguer(Method methode, Object[] arguments) throws Throwable {
        try {
            return methode.invoke(client, arguments);
        } catch (InvocationTargetException panne) {
            throw panne.getCause();
        }
    }
}
