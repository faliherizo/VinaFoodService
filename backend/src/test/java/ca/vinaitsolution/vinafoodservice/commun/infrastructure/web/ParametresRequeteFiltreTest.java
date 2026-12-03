package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.apache.tomcat.util.http.InvalidParameterException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ParametresRequeteFiltreTest {

    private final ParametresRequeteFiltre filtre = new ParametresRequeteFiltre();

    /** Requête dont Tomcat ne sait pas lire les paramètres (plus de 1 000, ou paramètre sans nom). */
    private static final class ParametresIllisibles extends MockHttpServletRequest {
        @Override
        public Map<String, String[]> getParameterMap() {
            throw new InvalidParameterException("trop de paramètres");
        }
    }

    @Test
    void doitRefuserEn400UneRequeteAuxParametresIllisiblesSansAppelerLaSuite() throws Exception {
        // Arrange
        MockHttpServletResponse reponse = new MockHttpServletResponse();
        MockFilterChain suite = new MockFilterChain();

        // Act
        filtre.doFilter(new ParametresIllisibles(), reponse, suite);

        // Assert
        assertThat(reponse.getStatus()).isEqualTo(400);
        assertThat(suite.getRequest()).isNull();
    }

    @Test
    void doitLaisserPasserUneRequeteAuxParametresLisibles() throws Exception {
        // Arrange
        MockHttpServletRequest requete = new MockHttpServletRequest();
        requete.addParameter("axe", "MEDECIN");
        MockFilterChain suite = new MockFilterChain();

        // Act
        filtre.doFilter(requete, new MockHttpServletResponse(), suite);

        // Assert
        assertThat(suite.getRequest()).isSameAs(requete);
    }
}
