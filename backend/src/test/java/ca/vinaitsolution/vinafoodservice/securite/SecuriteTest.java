package ca.vinaitsolution.vinafoodservice.securite;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Refus par défaut, tenant obligatoire dans le jeton, erreurs RFC 9457 corrélées (normes §8, OWASP API1/API5/API8). */
class SecuriteTest extends IntegrationPostgres {

    private static final String UNITES = "/api/v1/installations/" + UUID.randomUUID() + "/lieux-stockage";
    private final String lecteur = Jetons.porteur(UUID.randomUUID(), "organisation.lire", "organisation.administrer");

    @Test
    void doitExigerUnJetonEtRepondreEnProbleme() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(UNITES));

        // Assert
        reponse.andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.code").value("commun.securite.non-authentifie"))
                .andExpect(jsonPath("$.instance").value(startsWith("urn:vinafood:requete:")));
    }

    @Test
    void doitIsolerChaqueReponseParOrigine() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(UNITES));

        // Assert
        reponse.andExpect(header().string("Cross-Origin-Opener-Policy", "same-origin"))
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(header().string("Cross-Origin-Embedder-Policy", "require-corp"))
                .andExpect(header().string("Permissions-Policy", startsWith("accelerometer=()")))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void doitRejeterUnJetonSansTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(UNITES).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteurSansLocataire("patient.lire")));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitRejeterUnJetonSansSujet() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(UNITES).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteurSansSujet(UUID.randomUUID(), "patient.lire")));

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("commun.securite.non-authentifie"));
    }

    @Test
    void doitRejeterUnJetonFalsifie() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(UNITES).header(HttpHeaders.AUTHORIZATION, lecteur + "x"));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitRefuserToutRouteNonDeclaree() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/inconnue").header(HttpHeaders.AUTHORIZATION, lecteur));

        // Assert
        reponse.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("commun.securite.acces-refuse"));
    }

    @Test
    void doitRefuserUnIdentifiantMalFormeDansLeChemin() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/installations/pas-un-uuid/lieux-stockage").header(HttpHeaders.AUTHORIZATION,
                lecteur));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("id"));
    }

    @Test
    void doitRefuserUnCaractereNulDansUnTexteSansErreurServeur() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, lecteur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"CAMP-NORD\", \"nom\": \"Camp\\u0000Nord\"}"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("commun.requete.illisible"));
    }

    @Test
    void doitRefuserUnCaractereNulDansUnParametreSansErreurServeur() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/audit/consultations").param("acteur", "Trem\u0000blay")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "audit.consultations.lire")));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("commun.requete.illisible"));
    }

    @Test
    void doitRefuserUnCorpsIllisible() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, lecteur)
                .contentType(MediaType.APPLICATION_JSON).content("{pas du json"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("commun.requete.illisible"));
    }

    @Test
    void doitRefuserUnFormatDeContenuNonPrisEnCharge() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, lecteur)
                .contentType(MediaType.TEXT_PLAIN).content("nom=Camp Nord"));

        // Assert
        reponse.andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.code").value("commun.http.415"));
    }

    @Test
    void doitExposerLaSondeDeSanteSansAuthentification() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/actuator/health"));

        // Assert
        reponse.andExpect(status().isOk());
    }
}
