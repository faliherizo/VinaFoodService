package ca.vinaitsolution.vinafoodservice.prevision.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contingents et cédules de bout en bout sur PostgreSQL réel (VF-07a, CA-1 à CA-5). */
class ContingentControllerTest extends IntegrationPostgres {

    private static final String CONTINGENTS = "/api/v1/prevision/contingents";
    private static final String EQUIPE_A = "{\"nom\": \"Équipe A\", \"effectif\": 120}";

    private final UUID locataire = UUID.randomUUID();
    private final String conseillere = Jetons.porteur(locataire, "prevision.lire", "prevision.ecrire", "organisation.lire",
            "organisation.administrer");

    @Test
    void doitListerLesContingentsAvecLeursCedules() throws Exception {
        // Arrange
        String camp = site(conseillere, "CAMP");
        String contingent = idCree(creer(EQUIPE_A, conseillere));
        cedule(contingent, camp, conseillere).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(CONTINGENTS).header(HttpHeaders.AUTHORIZATION, conseillere));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Équipe A"))
                .andExpect(jsonPath("$[0].effectif").value(120))
                .andExpect(jsonPath("$[0].cedules[0].siteId").value(camp))
                .andExpect(jsonPath("$[0].cedules[0].joursPresents").value(14))
                .andExpect(jsonPath("$[0].cedules[0].joursAbsents").value(7))
                .andExpect(jsonPath("$[0].cedules[0].premiereArrivee").value("2026-11-02"));
    }

    @Test
    void doitIndiquerLEmplacementDuContingentCree() throws Exception {
        // Act
        ResultActions reponse = creer(EQUIPE_A, conseillere);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(CONTINGENTS + "/")));
    }

    @Test
    void doitRefuserUnNomDeContingentDejaUtilise() throws Exception {
        // Arrange
        creer(EQUIPE_A, conseillere).andExpect(status().isCreated());

        // Act
        ResultActions reponse = creer(EQUIPE_A, conseillere);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("prevision.contingent.nom-deja-utilise"));
    }

    @Test
    void doitRapporterLesChampsInvalidesDuContingent() throws Exception {
        // Act
        ResultActions reponse = creer("{\"nom\": \"A\", \"effectif\": 0}", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(contains("nom", "effectif")));
    }

    @Test
    void doitRefuserUnEffectifDecimal() throws Exception {
        // Act
        ResultActions reponse = creer("{\"nom\": \"Équipe A\", \"effectif\": 12.5}", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserLaCeduleDUnContingentDUnAutreTenant() throws Exception {
        // Arrange
        String contingent = idCree(creer(EQUIPE_A, conseillere));
        String autre = Jetons.porteur(UUID.randomUUID(), "prevision.ecrire", "organisation.lire", "organisation.administrer");
        String camp = site(autre, "CAMP");

        // Act
        ResultActions reponse = cedule(contingent, camp, autre);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("prevision.contingent.introuvable"));
    }

    @Test
    void doitRefuserLeSiteDUnAutreTenant() throws Exception {
        // Arrange
        String contingent = idCree(creer(EQUIPE_A, conseillere));
        String ailleurs = site(Jetons.porteur(UUID.randomUUID(), "organisation.lire", "organisation.administrer"), "CAMP");

        // Act
        ResultActions reponse = cedule(contingent, ailleurs, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("siteId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("prevision.cedule.site-inconnu"));
    }

    @Test
    void doitRefuserUneCeduleDejaDefinie() throws Exception {
        // Arrange
        String camp = site(conseillere, "CAMP");
        String contingent = idCree(creer(EQUIPE_A, conseillere));
        cedule(contingent, camp, conseillere).andExpect(status().isCreated());

        // Act
        ResultActions reponse = cedule(contingent, camp, conseillere);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("prevision.cedule.deja-definie"));
    }

    @Test
    void doitNeListerAucunContingentDUnAutreTenant() throws Exception {
        // Arrange
        creer(EQUIPE_A, conseillere).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(CONTINGENTS)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "prevision.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitRefuserLaCreationSansPermissionDEcrire() throws Exception {
        // Act
        ResultActions reponse = creer(EQUIPE_A, Jetons.porteur(locataire, "prevision.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaLectureSansPermission() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(CONTINGENTS).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteur(locataire, "organisation.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions creer(String corps, String jeton) throws Exception {
        return mvc.perform(post(CONTINGENTS).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private ResultActions cedule(String contingent, String site, String jeton) throws Exception {
        return mvc.perform(post(CONTINGENTS + "/" + contingent + "/cedules").header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{\"siteId\": \"" + site
                        + "\", \"joursPresents\": 14, \"joursAbsents\": 7, \"premiereArrivee\": \"2026-11-02\"}"));
    }

    private String site(String jeton, String code) throws Exception {
        return idCree(mvc.perform(post("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"" + code + "\", \"nom\": \"Camp du lac\"}")));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
