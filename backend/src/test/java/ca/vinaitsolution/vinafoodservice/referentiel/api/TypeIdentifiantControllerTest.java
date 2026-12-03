package ca.vinaitsolution.vinafoodservice.referentiel.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Console d'administration des types d'identifiant (ST-13, CA-1) de bout en bout, sur PostgreSQL réel. */
class TypeIdentifiantControllerTest extends IntegrationPostgres {

    static final String TYPES = "/api/v1/referentiels/types-identifiant";
    static final String NAS = """
            {"code": "NAS", "libelles": {"fr-CA": "Numéro d'assurance sociale", "en-CA": "SIN"},
             "portee": "LOCATAIRE", "algorithmeValidation": "LUHN", "sensibilite": "ELEVEE",
             "caracteresVisibles": 3, "estUnique": true, "exigeMotifDemasquage": true}""";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "referentiel.lire", "referentiel.administrer");

    @Test
    void doitCreerUnTypeEtLeLister() throws Exception {
        // Arrange
        creer(NAS);

        // Act
        ResultActions reponse = mvc.perform(get(TYPES).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("NAS"))
                .andExpect(jsonPath("$[0].estActif").value(false))
                .andExpect(jsonPath("$[0].libelles.en-CA").value("SIN"));
    }

    @Test
    void doitRepondreCreeAvecLAdresseDuType() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post(TYPES).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(NAS));

        // Assert
        reponse.andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, org.hamcrest.Matchers.startsWith(TYPES + "/")));
    }

    @Test
    void doitRefuserUnCodeDejaUtilise() throws Exception {
        // Arrange
        creer(NAS);

        // Act
        ResultActions reponse = mvc.perform(post(TYPES).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(NAS));

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("referentiel.type-identifiant.code-deja-utilise"));
    }

    @Test
    void doitRapporterLesErreursDeChampsEnProblemeRfc9457() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post(TYPES).header(HttpHeaders.AUTHORIZATION, administrateur)
                .header(HttpHeaders.ACCEPT_LANGUAGE, "en-CA")
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"x\", \"libelles\": {}}"));

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.code").value("commun.validation.invalide"))
                .andExpect(jsonPath("$.title").value("The request contains invalid values"))
                .andExpect(jsonPath("$.erreurs[*].champ").value(containsInAnyOrder("code", "libelles", "portee",
                        "sensibilite", "caracteresVisibles", "algorithmeValidation")));
    }

    @Test
    void doitRefuserDActiverLeNasSansJustification() throws Exception {
        // Arrange
        String id = creer(NAS);

        // Act
        ResultActions reponse = mvc.perform(post(TYPES + "/" + id + "/activation")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("justification"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.type-identifiant.justification-requise"));
    }

    @Test
    void doitActiverLeNasAvecUneJustification() throws Exception {
        // Arrange
        String id = creer(NAS);

        // Act
        ResultActions reponse = mvc.perform(post(TYPES + "/" + id + "/activation")
                .header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON)
                .content("{\"justification\": \"Exigé par le programme de surveillance provincial\"}"));

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(get(TYPES).param("actifsSeulement", "true").header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(jsonPath("$[0].justificationActivation")
                        .value("Exigé par le programme de surveillance provincial"));
    }

    @Test
    void doitDesactiverUnType() throws Exception {
        // Arrange
        String id = creer(NAS.replace("ELEVEE", "MODEREE"));

        // Act
        ResultActions reponse = mvc.perform(post(TYPES + "/" + id + "/desactivation")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(get(TYPES).param("actifsSeulement", "true").header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitRepondreIntrouvablePourLeTypeDUnAutreTenant() throws Exception {
        // Arrange
        String id = creer(NAS);
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "referentiel.administrer");

        // Act
        ResultActions reponse = mvc.perform(post(TYPES + "/" + id + "/desactivation")
                .header(HttpHeaders.AUTHORIZATION, autreTenant));

        // Assert
        reponse.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("referentiel.type-identifiant.introuvable"));
    }

    @Test
    void doitRefuserLaCreationSansLaPermissionDAdministrer() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(locataire, "referentiel.lire");

        // Act
        ResultActions reponse = mvc.perform(post(TYPES).header(HttpHeaders.AUTHORIZATION, lecteur)
                .contentType(MediaType.APPLICATION_JSON).content(NAS));

        // Assert
        reponse.andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("commun.securite.acces-refuse"));
    }

    private String creer(String corps) throws Exception {
        String reponse = mvc.perform(post(TYPES).header(HttpHeaders.AUTHORIZATION, administrateur)
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }
}
