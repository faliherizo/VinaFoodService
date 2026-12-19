package ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesObjetAdaptateur;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat du stockage de binaires contre un serveur compatible S3 réel (MinIO, même image épinglée que les photographies). */
@Tag("integration")
class StockageBinairesObjetAdaptateurTest implements StockageBinairesContrat {

    private static final String SEAU = "binaires-essai";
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
    public StockageBinaires stockage() {
        return new StockageBinairesObjetAdaptateur(client, SEAU);
    }

    @Test
    void doitDeposerAvecLeTypeDeMedia() {
        // Arrange
        String cle = "essai/" + UUID.randomUUID();

        // Act
        stockage().deposer(cle, new byte[] {1}, "application/pdf");

        // Assert
        assertThat(client.headObject(tete -> tete.bucket(SEAU).key(cle)).contentType()).isEqualTo("application/pdf");
    }

    @Test
    void doitEchouerQuandLeSeauRefuseDesClesDUneSuppressionGroupee() {
        // Arrange
        String prefixe = "essai/" + UUID.randomUUID() + "/";
        stockage().deposer(prefixe + "piece", new byte[] {1}, "image/png");
        StockageBinaires refusant = new StockageBinairesObjetAdaptateur(clientRefusantLesSuppressions(), SEAU);

        // Act
        Throwable refus = catchThrowable(() -> refusant.retirerPrefixe(prefixe));

        // Assert
        assertThat(refus).isInstanceOf(S3Exception.class).hasMessageContaining("1 binaires non retirés").hasMessageContaining("AccessDenied");
    }

    private static S3Client clientRefusantLesSuppressions() {
        return (S3Client) Proxy.newProxyInstance(S3Client.class.getClassLoader(), new Class<?>[]{S3Client.class},
                (mandataire, methode, arguments) -> "deleteObjects".equals(methode.getName())
                        ? DeleteObjectsResponse.builder().errors(S3Error.builder().key("essai/refusee").code("AccessDenied").build()).build()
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
