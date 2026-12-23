package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.apache.catalina.connector.Response;
import org.apache.coyote.ActionCode;
import org.apache.coyote.ActionHook;
import org.apache.coyote.OutputBuffer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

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
        ByteArrayOutputStream ecrits = new ByteArrayOutputStream();
        Response reponse = reponseEcrivable(400, ecrits);
        reponse.setErrorReported();

        // Act
        valveFrancaise.report(null, reponse, null);

        // Assert
        assertThat(reponse.getContentType()).isNull();
        assertThat(ecrits.size()).isZero();
    }

    private final ProblemeConteneurValve valveFrancaise = new ProblemeConteneurValve(new StaticMessageSource(),
            new FixedLocaleResolver(Locale.CANADA_FRENCH), JsonMapper.builder().build());

    /**
     * Réponse en erreur signalée (comme par {@code sendError}), dont la connexion permet d'écrire et dont les octets écrits sont
     * recueillis. Le crochet de Coyote n'est posé que par le connecteur ({@code setHook} n'est visible que du paquet) : il est posé ici
     * par réflexion.
     */
    private static Response reponseEcrivable(int statut, ByteArrayOutputStream ecrits) {
        org.apache.coyote.Response coyote = new org.apache.coyote.Response();
        coyote.setStatus(statut);
        coyote.setOutputBuffer(new OutputBuffer() {
            @Override
            public int doWrite(ByteBuffer morceau) {
                int taille = morceau.remaining();
                byte[] octets = new byte[taille];
                morceau.get(octets);
                ecrits.writeBytes(octets);
                return taille;
            }

            @Override
            public long getBytesWritten() {
                return ecrits.size();
            }
        });
        ActionHook crochet = (code, parametre) -> {
            if (code == ActionCode.IS_IO_ALLOWED) {
                ((AtomicBoolean) parametre).set(true);
            }
        };
        try {
            Method poser = org.apache.coyote.Response.class.getDeclaredMethod("setHook", ActionHook.class);
            poser.setAccessible(true);
            poser.invoke(coyote, crochet);
        } catch (ReflectiveOperationException impossible) {
            throw new IllegalStateException(impossible);
        }
        Response reponse = new Response(coyote);
        reponse.setError();
        return reponse;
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
