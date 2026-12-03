package ca.vinaitsolution.vinafoodservice.securite;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Écart E-19, sur un vrai Tomcat (MockMvc ne traverse ni le conteneur ni sa répartition d'erreur) : les refus produits hors de
 * Spring MVC — paramètres illisibles, requête trop longue — sont rendus au format RFC 9457 et comptés 400 par les métriques.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ErreursConteneurTest extends IntegrationPostgres {

    private static final String PROBLEME = "application/problem+json";
    private static final String VENTILATION = "/api/v1/analytique/indicateurs/0f3c2b1a-0000-4000-8000-000000000001/resultat/ventilation";
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private MeterRegistry metriques;

    private HttpResponse<String> lire(String cheminEtRequete) throws IOException, InterruptedException {
        HttpRequest requete = HttpRequest.newBuilder(URI.create("http://localhost:" + port + cheminEtRequete))
                .header("Accept-Language", "en-CA").GET().build();
        return CLIENT.send(requete, HttpResponse.BodyHandlers.ofString());
    }

    private static String parametres(int nombre) {
        return "a=1" + "&a=1".repeat(nombre - 1);
    }

    @Test
    void doitRefuserTropDeParametresAuFormatDesErreursDeLAPI() throws Exception {
        // Act
        HttpResponse<String> reponse = lire("/api/v1/surveillance/cas?" + parametres(1_100));

        // Assert
        assertThat(reponse.statusCode()).isEqualTo(400);
        assertThat(reponse.headers().firstValue("Content-Type")).hasValueSatisfying(type -> assertThat(type).startsWith(PROBLEME));
        assertThat(reponse.headers().firstValue("X-Request-Id")).isPresent();
        assertThat(reponse.body()).contains("\"code\":\"commun.requete.illisible\"", "\"title\":\"The request body cannot be read\"");
    }

    @Test
    void doitCompterEn400UnParametreIllisibleLuParUneRegleDAcces() throws Exception {
        // Act
        HttpResponse<String> reponse = lire(VENTILATION + "?=x&axe=MEDECIN");

        // Assert
        Collection<Timer> erreursServeur = metriques.find("http.server.requests").tag("exception", "InvalidParameterException").timers();
        assertThat(reponse.statusCode()).isEqualTo(400);
        assertThat(reponse.headers().firstValue("Content-Type")).hasValueSatisfying(type -> assertThat(type).startsWith(PROBLEME));
        assertThat(erreursServeur).isEmpty();
    }

    @Test
    void doitRendreAuFormatRfc9457UneRequeteRefuseeParLeConteneur() throws Exception {
        // Act
        HttpResponse<String> reponse = lire("/api/v1/surveillance/cas?" + "a=1&".repeat(3_000));

        // Assert
        assertThat(reponse.statusCode()).isEqualTo(400);
        assertThat(reponse.headers().firstValue("Content-Type")).hasValueSatisfying(type -> assertThat(type).startsWith(PROBLEME));
        assertThat(reponse.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(reponse.body()).contains("\"code\":\"commun.requete.illisible\"").doesNotContain("<html", "Tomcat");
    }
}
