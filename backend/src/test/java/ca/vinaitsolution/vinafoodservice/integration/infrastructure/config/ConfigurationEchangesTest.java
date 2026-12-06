package ca.vinaitsolution.vinafoodservice.integration.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.SecretsConnecteurs;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Secrets des connecteurs lus du coffre (JSON {@code <tenant>/<référence>}) ; aucun secret fourni : coffre vide. Secrets FICTIFS. */
class ConfigurationEchangesTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.fromString("0f28a5e0-0000-4000-8000-000000000028"));

    @Test
    void doitLireLesSecretsDuCoffre() {
        // Arrange
        ProprietesEchanges proprietes = proprietes("{\"" + LOCATAIRE.valeur() + "/fournisseur-essai\":\"secret-fictif\"}");

        // Act
        SecretsConnecteurs secrets = new ConfigurationEchanges().secretsConnecteurs(proprietes, JSON);

        // Assert
        assertThat(secrets.secret(LOCATAIRE, new ReferenceSecret("fournisseur-essai"))).contains("secret-fictif");
    }

    @Test
    void doitPartirDUnCoffreVideSansSecretFourni() {
        // Act
        SecretsConnecteurs secrets = new ConfigurationEchanges().secretsConnecteurs(proprietes(""), JSON);

        // Assert
        assertThat(secrets.secret(LOCATAIRE, new ReferenceSecret("fournisseur-essai"))).isEmpty();
    }

    private static ProprietesEchanges proprietes(String secrets) {
        return new ProprietesEchanges(secrets, false, null, null, 0, false, null);
    }
}
