package ca.vinaitsolution.vinafoodservice.identite.infrastructure.mandataire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VM-06b (ADR 0058) sur un vrai Tomcat : la boucle locale est un mandataire déclaré (profil de test, comme en développement) ; son
 * {@code X-Forwarded-For} est cru et l'adresse de l'établissement qu'il annonce dispense du second facteur. Sans en-tête, l'adresse
 * est celle de la socket, hors des plages internes du tenant : le second facteur est exigé.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MandatairesDeConfianceTomcatTest extends IntegrationPostgres {

    @LocalServerPort
    private int port;

    @Autowired
    private HachageMotDePasse hachage;

    @Test
    void doitCroireLAdresseAnnonceeParUnMandataireDeclare() throws Exception {
        // Arrange
        CompteSurTomcat compte = new CompteSurTomcat(hachage);

        // Act
        int statut = compte.connecter(port, CompteSurTomcat.ADRESSE_INTERNE);

        // Assert
        assertThat(statut).isEqualTo(201);
    }

    @Test
    void doitTenirLAdresseDeLaSocketSansEnTete() throws Exception {
        // Arrange
        CompteSurTomcat compte = new CompteSurTomcat(hachage);

        // Act
        int statut = compte.connecter(port, "");

        // Assert
        assertThat(statut).isEqualTo(403);
    }
}
