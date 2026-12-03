package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationFiltreTest {

    private static final UUID GENEREE = UUID.fromString("11111111-2222-4333-8444-555555555555");
    private final CorrelationFiltre filtre = new CorrelationFiltre(() -> GENEREE);

    @Test
    void doitReprendreUneCorrelationRecueSure() throws Exception {
        // Arrange
        MockHttpServletRequest requete = new MockHttpServletRequest();
        requete.addHeader(CorrelationFiltre.ENTETE, "abc-12345678");
        MockHttpServletResponse reponse = new MockHttpServletResponse();

        // Act
        filtre.doFilter(requete, reponse, new MockFilterChain());

        // Assert
        assertThat(reponse.getHeader(CorrelationFiltre.ENTETE)).isEqualTo("abc-12345678");
    }

    @ParameterizedTest
    @ValueSource(strings = {"court", "contient espaces 1234", "<script>alert(1)</script>"})
    void doitRemplacerUneCorrelationRecueDouteuse(String recue) throws Exception {
        // Arrange
        MockHttpServletRequest requete = new MockHttpServletRequest();
        requete.addHeader(CorrelationFiltre.ENTETE, recue);
        MockHttpServletResponse reponse = new MockHttpServletResponse();

        // Act
        filtre.doFilter(requete, reponse, new MockFilterChain());

        // Assert
        assertThat(reponse.getHeader(CorrelationFiltre.ENTETE)).isEqualTo(GENEREE.toString());
    }

    @Test
    void doitGenererUneCorrelationQuandIlNyEnAPas() throws Exception {
        // Arrange
        MockHttpServletResponse reponse = new MockHttpServletResponse();

        // Act
        filtre.doFilter(new MockHttpServletRequest(), reponse, new MockFilterChain());

        // Assert
        assertThat(reponse.getHeader(CorrelationFiltre.ENTETE)).isEqualTo(GENEREE.toString());
    }
}
