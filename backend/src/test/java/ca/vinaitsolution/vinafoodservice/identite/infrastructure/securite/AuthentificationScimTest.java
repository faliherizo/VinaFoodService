package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.JetonScimEmisReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.VerifierJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.JetonScimEmisVue;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Authentification du client SCIM d'un tenant (ADR 0111) : le tenant pour principal, aucune permission, jamais le secret. */
class AuthentificationScimTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final String JETON = TENANT.valeur() + "." + "s".repeat(43);

    @Test
    void doitPorterLeTenantPourPrincipalEtLaSeuleAutoriteSCIM() {
        // Act
        AuthentificationScim authentification = new AuthentificationScim(TENANT);

        // Assert
        assertThat(authentification.getPrincipal()).isEqualTo(TENANT);
        assertThat(authentification.getCredentials()).isEqualTo("");
        assertThat(authentification.isAuthenticated()).isTrue();
        assertThat(authentification.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly(ReglesAccesScim.AUTORITE);
    }

    @Test
    void doitEtreEgaleAuxAuthentificationsDuMemeTenantSeulement() {
        // Arrange
        AuthentificationScim authentification = new AuthentificationScim(TENANT);

        // Act
        boolean egale = authentification.equals(new AuthentificationScim(TENANT));

        // Assert
        assertThat(egale).isTrue();
        assertThat(authentification).hasSameHashCodeAs(new AuthentificationScim(TENANT))
                .isNotEqualTo(new AuthentificationScim(new LocataireId(UUID.randomUUID()))).isNotEqualTo(TENANT);
    }

    @Test
    void doitExigerLeTenant() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new AuthentificationScim(null));
    }

    @Test
    void doitMasquerLeJetonDansToutTexteDeDiagnostic() {
        // Act
        String textes = new JetonScimEmisVue(JETON, Instant.EPOCH) + " " + new JetonScimEmisReponse(JETON, Instant.EPOCH) + " "
                + new VerifierJetonScimRequete(JETON);

        // Assert
        assertThat(textes).doesNotContain("sss").contains("***", "1970-01-01T00:00:00Z");
    }
}
