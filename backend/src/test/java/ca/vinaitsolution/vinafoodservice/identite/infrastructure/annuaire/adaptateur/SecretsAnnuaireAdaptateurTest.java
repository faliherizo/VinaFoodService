package ca.vinaitsolution.vinafoodservice.identite.infrastructure.annuaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Secrets des comptes de service fournis par le coffre (ADR 0045) : un secret vide ne configure pas l'annuaire du tenant. */
class SecretsAnnuaireAdaptateurTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());

    @Test
    void doitTenirPourNonConfigureUnSecretVideDuCoffre() {
        // Arrange
        SecretsAnnuaireAdaptateur secrets = new SecretsAnnuaireAdaptateur(Map.of(TENANT.valeur(), ""));

        // Act
        boolean configure = secrets.estConfigure(TENANT);

        // Assert
        assertThat(configure).isFalse();
    }

    @Test
    void doitTenirPourConfigureUnTenantDontLeCoffreFournitLeSecret() {
        // Arrange
        SecretsAnnuaireAdaptateur secrets = new SecretsAnnuaireAdaptateur(Map.of(TENANT.valeur(), "secret-du-compte"));

        // Act
        boolean configure = secrets.estConfigure(TENANT);

        // Assert
        assertThat(configure).isTrue();
    }

    @Test
    void doitRemettreLeSecretDuTenantQuandLeCoffreLeFournit() {
        // Arrange
        SecretsAnnuaireAdaptateur secrets = new SecretsAnnuaireAdaptateur(Map.of(TENANT.valeur(), "secret-du-compte"));

        // Act
        Optional<String> secret = secrets.secret(TENANT);

        // Assert
        assertThat(secret).contains("secret-du-compte");
    }
}
