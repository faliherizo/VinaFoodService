package ca.vinaitsolution.vinafoodservice.identite.infrastructure.mandataire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VM-06b (ADR 0058) sur un vrai Tomcat dont les mandataires déclarés n'incluent pas la boucle locale (comme en production : les seuls
 * sous-réseaux du répartiteur) : un poste qui se connecte directement et prétend, par {@code X-Forwarded-For}, venir de l'établissement
 * n'est pas cru — son adresse reste celle de la socket et le second facteur est exigé.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.tomcat.remoteip.internal-proxies=192[.]0[.]2[.]1")
class MandataireNonDeclareTomcatTest extends IntegrationPostgres {

    @LocalServerPort
    private int port;

    @Autowired
    private HachageMotDePasse hachage;

    @Test
    void doitIgnorerLAdresseAnnonceeParUnPosteQuiNEstPasUnMandataireDeclare() throws Exception {
        // Arrange
        CompteSurTomcat compte = new CompteSurTomcat(hachage);

        // Act
        int statut = compte.connecter(port, CompteSurTomcat.ADRESSE_INTERNE);

        // Assert
        assertThat(statut).isEqualTo(403);
    }
}
