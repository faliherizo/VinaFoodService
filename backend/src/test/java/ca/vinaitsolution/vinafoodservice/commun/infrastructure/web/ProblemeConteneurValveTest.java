package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.apache.catalina.connector.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Le rendu complet est vérifié sur un vrai Tomcat (ErreursConteneurTest) ; ici, le choix du code et les cas sans rendu. */
class ProblemeConteneurValveTest {

    @ParameterizedTest
    @CsvSource({"BAD_REQUEST, commun.requete.illisible", "URI_TOO_LONG, commun.http.414",
            "REQUEST_HEADER_FIELDS_TOO_LARGE, commun.http.431", "NOT_IMPLEMENTED, commun.erreur-interne",
            "HTTP_VERSION_NOT_SUPPORTED, commun.erreur-interne"})
    void doitAssocierAuStatutLeCodeDesErreursDeLAPI(HttpStatus statut, String code) {
        // Act
        String associe = ProblemeConteneurValve.code(statut);

        // Assert
        assertThat(associe).isEqualTo(code);
    }

    @Test
    void doitTraiterUnStatutInconnuCommeUneErreurInterne() {
        // Act
        String associe = ProblemeConteneurValve.code(null);

        // Assert
        assertThat(associe).isEqualTo("commun.erreur-interne");
    }

    @Test
    void doitDonnerLaRaisonHttpCommeTitreDeRepli() {
        // Act
        String raison = ProblemeConteneurValve.raison(HttpStatus.URI_TOO_LONG);

        // Assert
        assertThat(raison).isEqualTo("URI Too Long");
    }

    @Test
    void doitNeDonnerAucunTitreDeRepliAUnStatutInconnu() {
        // Act
        String raison = ProblemeConteneurValve.raison(null);

        // Assert
        assertThat(raison).isEmpty();
    }

    private static Response reponse(int statut) {
        org.apache.coyote.Response coyote = new org.apache.coyote.Response();
        coyote.setStatus(statut);
        return new Response(coyote);
    }

    private final ProblemeConteneurValve valve = new ProblemeConteneurValve(new StaticMessageSource(), new AcceptHeaderLocaleResolver(),
            JsonMapper.builder().build());

    @Test
    void doitNeRienRendreSansErreur() {
        // Arrange
        Response reponse = reponse(200);

        // Act
        valve.report(null, reponse, null);

        // Assert
        assertThat(reponse.getContentType()).isNull();
    }

    @Test
    void doitNeRienRendreUneErreurDejaRendue() {
        // Arrange
        Response reponse = reponse(400);
        reponse.setErrorReported();

        // Act
        valve.report(null, reponse, null);

        // Assert
        assertThat(reponse.getContentType()).isNull();
    }

    @Test
    void doitNeRienRendreQuandLaConnexionNePermetPlusDEcrire() {
        // Arrange
        Response reponse = reponse(400);

        // Act
        valve.report(null, reponse, null);

        // Assert
        assertThat(reponse.getContentType()).isNull();
    }
}
