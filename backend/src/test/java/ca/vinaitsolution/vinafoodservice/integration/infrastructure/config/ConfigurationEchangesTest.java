package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesCoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur.CoffreSecretsAwsAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Coffre des secrets des connecteurs choisi par configuration (VF-61, ADR 0188) : local (JSON {@code <tenant>/<référence>}, vide sans
 * secret fourni) ou AWS Secrets Manager (préfixe, région, point d'accès déclaré) ; garde et relecture minimale par défaut. FICTIFS.
 */
class ConfigurationEchangesTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.fromString("0f28a5e0-0000-4000-8000-000000000028"));
    private static final ReferenceSecret REFERENCE = new ReferenceSecret("fournisseur-essai");

    @Test
    void doitLireLesSecretsDuCoffreLocal() {
        // Arrange
        ProprietesEchanges proprietes = proprietes("{\"" + LOCATAIRE.valeur() + "/fournisseur-essai\":\"secret-fictif\"}");

        // Act
        CoffreSecrets coffre = new ConfigurationEchanges().coffreSecrets(proprietes, coffre(null, null), JSON);

        // Assert
        assertThat(coffre.lire(LOCATAIRE, REFERENCE).courante()).isEqualTo(new ValeurSecrete("secret-fictif"));
    }

    @Test
    void doitPartirDUnCoffreLocalVideSansSecretFourni() {
        // Act
        CoffreSecrets coffre = new ConfigurationEchanges().coffreSecrets(proprietes(""), coffre(null, null), JSON);

        // Assert
        assertThatExceptionOfType(SecretIntrouvable.class).isThrownBy(() -> coffre.lire(LOCATAIRE, REFERENCE));
    }

    @Test
    void doitInterrogerSecretsManagerQuandLaConfigurationLeChoisit() {
        // Act
        CoffreSecrets coffre = new ConfigurationEchanges().coffreSecrets(proprietes(""), coffre(ProprietesCoffreSecrets.Type.AWS,
                "vinafood-essai/echanges"), JSON);

        // Assert
        assertThat(coffre).isInstanceOf(CoffreSecretsAwsAdaptateur.class).hasToString("CoffreSecretsAwsAdaptateur[vinafood-essai/echanges]");
    }

    @Test
    void doitConstruireLeClientSurLePointDAccesDeclare() {
        // Arrange
        ProprietesCoffreSecrets proprietes = new ProprietesCoffreSecrets(ProprietesCoffreSecrets.Type.AWS, "p", "ca-west-1",
                URI.create("http://127.0.0.1:1"), null, null);

        // Act
        SecretsManagerClient client = ConfigurationEchanges.clientSecretsManager(proprietes);

        // Assert
        assertThat(client.serviceClientConfiguration().endpointOverride()).contains(URI.create("http://127.0.0.1:1"));
        assertThat(client.serviceClientConfiguration().region().id()).isEqualTo("ca-west-1");
        assertThat(client.serviceClientConfiguration().overrideConfiguration().apiCallTimeout()).contains(Duration.ofSeconds(5));
    }

    @Test
    void doitGarderLesSecretsSelonLesReglagesDExploitation() {
        // Arrange
        HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-20T12:00:00Z"));

        // Act
        SecretsConnecteurs secrets = new ConfigurationEchanges().secretsConnecteurs((locataire, reference) -> {
            throw new SecretIntrouvable();
        }, horloge, coffre(null, null));

        // Assert
        assertThat(secrets).hasToString("SecretsConnecteurs[0 secret(s) gardé(s)]");
    }

    @Test
    void doitAppliquerLesValeursParDefautDuCoffre() {
        // Act
        ProprietesCoffreSecrets proprietes = new ProprietesCoffreSecrets(null, null, " ", null, null, null);

        // Assert
        assertThat(proprietes.type()).isEqualTo(ProprietesCoffreSecrets.Type.LOCAL);
        assertThat(proprietes.prefixe()).isEmpty();
        assertThat(proprietes.region()).isEqualTo("ca-central-1");
        assertThat(proprietes.pointAccesDeclare()).isEmpty();
        assertThat(proprietes.garde()).isEqualTo(Duration.ofMinutes(5));
        assertThat(proprietes.relectureMinimale()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void doitGarderLesValeursFourniesDuCoffre() {
        // Act
        ProprietesCoffreSecrets proprietes = new ProprietesCoffreSecrets(ProprietesCoffreSecrets.Type.AWS, " p/echanges ", "ca-west-1",
                null, Duration.ZERO, Duration.ofSeconds(5));

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesCoffreSecrets(ProprietesCoffreSecrets.Type.AWS, "p/echanges", "ca-west-1", null,
                Duration.ZERO, Duration.ofSeconds(5)));
    }

    private static ProprietesEchanges proprietes(String secrets) {
        return new ProprietesEchanges(secrets, false, null, null, 0, false, null);
    }

    private static ProprietesCoffreSecrets coffre(ProprietesCoffreSecrets.Type type, String prefixe) {
        return new ProprietesCoffreSecrets(type, prefixe, null, null, null, null);
    }
}
