package ca.vinaitsolution.vinafoodservice.commun.api.controller;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class ErreurConteneurControllerTest {

    private final ErreurConteneurController controleur = new ErreurConteneurController(new StaticMessageSource());

    @ParameterizedTest
    @CsvSource({"BAD_REQUEST, commun.requete.illisible", "UNAUTHORIZED, commun.securite.non-authentifie",
            "FORBIDDEN, commun.securite.acces-refuse", "NOT_FOUND, commun.http.404", "SERVICE_UNAVAILABLE, commun.erreur-interne"})
    void doitAssocierAuStatutLeCodeDesErreursDeLAPI(HttpStatus statut, String code) {
        // Act
        String associe = ErreurConteneurController.code(statut);

        // Assert
        assertThat(associe).isEqualTo(code);
    }

    @Test
    void doitRendreLeStatutSignaleParLeConteneurAuFormatRfc9457() {
        // Arrange
        MockHttpServletRequest requete = new MockHttpServletRequest();
        requete.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 400);
        MockHttpServletResponse reponse = new MockHttpServletResponse();
        reponse.setHeader("X-Request-Id", "correlation-0002");

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.erreur(requete, reponse);

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(probleme.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.requete.illisible");
        assertThat(probleme.getBody().getInstance()).hasToString("urn:vinafood:requete:correlation-0002");
    }

    @Test
    void doitRendreUneErreurInterneQuandLeStatutEstAbsent() {
        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.erreur(new MockHttpServletRequest(), new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.erreur-interne");
    }

    @Test
    void doitRendreUneErreurInterneQuandLeStatutEstInconnu() {
        // Arrange
        MockHttpServletRequest requete = new MockHttpServletRequest();
        requete.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 999);

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.erreur(requete, new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
