package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** Refus de la chaîne SCIM au format RFC 7644 §3.12 (ADR 0111) : statut en texte, code stable dans {@code detail}. */
class ReponseErreurScimTest {

    private final MockHttpServletResponse reponse = new MockHttpServletResponse();

    @Test
    void doitRefuserAuFormatSCIM() throws Exception {
        // Act
        ReponseErreurScim.refuse(reponse);

        // Assert
        assertThat(reponse.getStatus()).isEqualTo(403);
        assertThat(reponse.getContentType()).startsWith("application/scim+json");
        assertThat(reponse.getContentAsString()).isEqualTo("{\"schemas\":[\"urn:ietf:params:scim:api:messages:2.0:Error\"],"
                + "\"status\":\"403\",\"detail\":\"identite.scim.refuse\"}");
    }

    @Test
    void doitPorterLeDefiPorteurSurUn401() throws Exception {
        // Act
        ReponseErreurScim.nonAuthentifie(reponse);

        // Assert
        assertThat(reponse.getStatus()).isEqualTo(401);
        assertThat(reponse.getHeader("WWW-Authenticate")).isEqualTo("Bearer realm=\"scim\"");
        assertThat(reponse.getContentAsString()).contains("\"status\":\"401\"", "identite.scim.non-authentifie");
    }
}
