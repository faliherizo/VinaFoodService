package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CoffreInjoignable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CoffreSecretsDistantContrat;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur.CoffreSecretsAwsAdaptateur;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/**
 * Coffre d'exploitation (VF-61, ADR 0188) face à une doublure locale du protocole JSON de Secrets Manager (aucun appel hors de la
 * machine, justificatifs FICTIFS) : contrat du port à travers le vrai client du SDK, nom {@code <préfixe>/<tenant>/<référence>},
 * étiquettes de version, secret binaire, accès refusé, erreur du service et coffre éteint.
 */
class CoffreSecretsAwsAdaptateurTest implements CoffreSecretsDistantContrat {

    private static final String PREFIXE = "vinafood-essai/echanges";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final DoublureSecretsManager doublure = new DoublureSecretsManager();

    @AfterEach
    void arreter() {
        doublure.close();
    }

    @Override
    public CoffreSecrets coffre(List<Depot> depots) {
        depots.forEach(depot -> {
            String nom = PREFIXE + "/" + depot.locataire().valeur() + "/" + depot.reference();
            doublure.deposer(nom, "AWSCURRENT", "{\"SecretString\":" + JSON.writeValueAsString(depot.courante()) + "}");
            depot.precedente().ifPresent(precedente -> doublure.deposer(nom, "AWSPREVIOUS",
                    "{\"SecretString\":" + JSON.writeValueAsString(precedente) + "}"));
        });
        return new CoffreSecretsAwsAdaptateur(client(doublure.adresse()), PREFIXE);
    }

    @Override
    public CoffreSecrets coffreInjoignable() {
        doublure.refuserTout(400, "AccessDeniedException");
        return new CoffreSecretsAwsAdaptateur(client(doublure.adresse()), PREFIXE);
    }

    @Test
    void doitDemanderLeSecretNommeSousLePrefixeEtLeTenantAvecSesEtiquettes() {
        // Arrange
        CoffreSecrets coffre = coffre(List.of(new Depot(TENANT, "fournisseur-essai", "secret-fictif", Optional.empty())));

        // Act
        coffre.lire(TENANT, new ReferenceSecret("fournisseur-essai"));

        // Assert
        String nom = PREFIXE + "/" + TENANT.valeur() + "/fournisseur-essai";
        assertThat(doublure.demandes()).containsExactly("secretsmanager.GetSecretValue " + nom + " AWSCURRENT",
                "secretsmanager.GetSecretValue " + nom + " AWSPREVIOUS");
    }

    @Test
    void doitTenirPourIntrouvableUnSecretBinaire() {
        // Arrange
        doublure.deposer(PREFIXE + "/" + TENANT.valeur() + "/binaire", "AWSCURRENT", "{\"SecretBinary\":\"AAEC\"}");
        CoffreSecrets coffre = new CoffreSecretsAwsAdaptateur(client(doublure.adresse()), PREFIXE);

        // Act & Assert
        assertThatExceptionOfType(SecretIntrouvable.class).isThrownBy(() -> coffre.lire(TENANT, new ReferenceSecret("binaire")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"InvalidRequestException", "ResourceNotFoundException"})
    void doitTenirPourIntrouvableUnSecretSupprimeOuMarquePourSuppression(String erreur) {
        // Arrange
        doublure.refuserTout(400, erreur);
        CoffreSecrets coffre = new CoffreSecretsAwsAdaptateur(client(doublure.adresse()), PREFIXE);

        // Act & Assert
        assertThatExceptionOfType(SecretIntrouvable.class).isThrownBy(() -> coffre.lire(TENANT, new ReferenceSecret("supprime")));
    }

    @Test
    void doitTenirLeCoffreInjoignableSurUneErreurDuService() {
        // Arrange
        doublure.refuserTout(500, "InternalServiceError");
        CoffreSecrets coffre = new CoffreSecretsAwsAdaptateur(client(doublure.adresse()), PREFIXE);

        // Act & Assert
        assertThatExceptionOfType(CoffreInjoignable.class).isThrownBy(() -> coffre.lire(TENANT, new ReferenceSecret("seul")));
    }

    @Test
    void doitTenirLeCoffreInjoignableQuandIlEstEteint() {
        // Arrange
        URI adresse = doublure.adresse();
        doublure.close();
        CoffreSecrets coffre = new CoffreSecretsAwsAdaptateur(client(adresse), PREFIXE);

        // Act & Assert
        assertThatExceptionOfType(CoffreInjoignable.class).isThrownBy(() -> coffre.lire(TENANT, new ReferenceSecret("seul")));
    }

    @Test
    void doitExigerUnClient() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new CoffreSecretsAwsAdaptateur(null, PREFIXE));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" ", PREFIXE + "/"})
    void doitExigerUnPrefixeSansBarreFinale(String prefixe) {
        // Arrange
        SecretsManagerClient client = client(doublure.adresse());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CoffreSecretsAwsAdaptateur(client, prefixe));
    }

    /** Client du SDK sur la doublure : justificatifs fictifs, un seul essai (aucune reprise qui allongerait les essais). */
    private static SecretsManagerClient client(URI adresse) {
        return SecretsManagerClient.builder().region(Region.CA_CENTRAL_1).endpointOverride(adresse)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("ESSAIFICTIF", "secret-fictif")))
                .httpClient(UrlConnectionHttpClient.create()).overrideConfiguration(reglage -> reglage.retryStrategy(
                        strategie -> strategie.maxAttempts(1))).build();
    }

    /** Doublure HTTP du protocole JSON 1.1 de Secrets Manager, sur l'hôte local : secrets par (nom, étiquette), demandes consignées. */
    private static final class DoublureSecretsManager implements AutoCloseable {

        private final HttpServer serveur;
        private final Map<String, String> reponses = new ConcurrentHashMap<>();
        private final List<String> demandes = new CopyOnWriteArrayList<>();
        private volatile int statutImpose;
        private volatile String erreurImposee;

        DoublureSecretsManager() {
            try {
                serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            } catch (IOException indisponible) {
                throw new UncheckedIOException(indisponible);
            }
            serveur.createContext("/", this::repondre);
            serveur.start();
        }

        URI adresse() {
            return URI.create("http://127.0.0.1:" + serveur.getAddress().getPort());
        }

        void deposer(String nom, String etiquette, String reponse) {
            reponses.put(nom + "|" + etiquette, reponse);
        }

        void refuserTout(int statut, String erreur) {
            statutImpose = statut;
            erreurImposee = erreur;
        }

        List<String> demandes() {
            return List.copyOf(demandes);
        }

        @Override
        public void close() {
            serveur.stop(0);
        }

        private void repondre(HttpExchange echange) throws IOException {
            JsonNode demande = JSON.readTree(echange.getRequestBody().readAllBytes());
            String nom = demande.path("SecretId").asString();
            String etiquette = demande.path("VersionStage").asString();
            demandes.add(echange.getRequestHeaders().getFirst("X-Amz-Target") + " " + nom + " " + etiquette);
            String reponse = reponses.get(nom + "|" + etiquette);
            if (erreurImposee != null) {
                envoyer(echange, statutImpose, erreurImposee, "{\"__type\":\"" + erreurImposee + "\",\"message\":\"fictif\"}");
            } else if (reponse == null) {
                envoyer(echange, 400, "ResourceNotFoundException", "{\"__type\":\"ResourceNotFoundException\",\"message\":\"fictif\"}");
            } else {
                envoyer(echange, 200, null, reponse);
            }
        }

        private static void envoyer(HttpExchange echange, int statut, String erreur, String corps) throws IOException {
            byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
            echange.getResponseHeaders().add("Content-Type", "application/x-amz-json-1.1");
            if (erreur != null) {
                echange.getResponseHeaders().add("x-amzn-ErrorType", erreur);
            }
            echange.sendResponseHeaders(statut, octets.length);
            try (OutputStream sortie = echange.getResponseBody()) {
                sortie.write(octets);
            }
        }
    }
}
