package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.annuaire.adaptateur.SecretsAnnuaireAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesAnnuaire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Secrets des comptes de service lus du coffre, par tenant, jamais divulgués (ADR 0045) ; réglages par défaut de l'annuaire. */
class ConfigurationAnnuaireTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final UUID TENANT = UUID.fromString("0f3c2b1a-0000-4000-8000-0000000002a1");

    @Test
    void doitLireLesSecretsParTenantSansLesDivulguer() {
        // Act
        SecretsAnnuaireAdaptateur secrets = new SecretsAnnuaireAdaptateur(ConfigurationAnnuaire.secrets(
                "{\"" + TENANT + "\": \"secret-du-compte\", \"" + UUID.randomUUID() + "\": \"\"}", JSON));

        // Assert
        assertThat(secrets.secret(new LocataireId(TENANT))).contains("secret-du-compte");
        assertThat(secrets.estConfigure(new LocataireId(TENANT))).isTrue();
        assertThat(secrets.estConfigure(new LocataireId(UUID.randomUUID()))).isFalse();
        assertThat(secrets.toString()).doesNotContain("secret-du-compte").contains("2 secret(s)");
    }

    @Test
    void doitNeRienLireDUnCoffreVide() {
        // Act
        Map<UUID, String> secrets = ConfigurationAnnuaire.secrets(" ", JSON);

        // Assert
        assertThat(secrets).isEmpty();
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"pas du json", "{\"pas-un-uuid\": \"secret-du-compte\"}", "[1, 2]"})
    void doitRefuserUnCoffreIllisibleSansCiterSaValeur(String texte) {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ConfigurationAnnuaire.secrets(texte, JSON))
                .satisfies(refus -> assertThat(refus.getMessage()).doesNotContain("secret-du-compte"))
                .satisfies(refus -> assertThat(refus.getCause()).isNull());
    }

    @Test
    void doitAppliquerLesReglagesParDefautSansDivulguerLesSecrets() {
        // Act
        ProprietesAnnuaire proprietes = new ProprietesAnnuaire("{\"x\": \"secret-du-compte\"}", Arrays.asList("10.0.0.0/8", " "), null,
                null, null, null, null);

        // Assert
        assertThat(proprietes.reseauxPermis()).containsExactly("10.0.0.0/8");
        assertThat(proprietes.portsPermis()).containsExactly(636, 3269);
        assertThat(proprietes.delaiConnexion()).isEqualTo(Duration.ofSeconds(3));
        assertThat(proprietes.delaiReponse()).isEqualTo(Duration.ofSeconds(5));
        assertThat(proprietes.liaisonsSimultanees()).isEqualTo(8);
        assertThat(proprietes.attenteLiaison()).isEqualTo(Duration.ofMillis(200));
        assertThat(proprietes.toString()).doesNotContain("secret-du-compte");
        assertThat(new ProprietesAnnuaire(null, null, null, null, null, null, null).reseauxPermis()).isEqualTo(List.of());
        assertThat(new ProprietesAnnuaire(null, null, List.of(1636), null, null, null, null).portsPermis()).containsExactly(1636);
    }

    @Test
    void doitPermettreLesPortsLdapsParDefautQuandLaListeDesPortsEstVide() {
        // Act
        ProprietesAnnuaire proprietes = new ProprietesAnnuaire(null, null, List.of(), null, null, null, null);

        // Assert
        assertThat(proprietes.portsPermis()).containsExactly(636, 3269);
    }
}
