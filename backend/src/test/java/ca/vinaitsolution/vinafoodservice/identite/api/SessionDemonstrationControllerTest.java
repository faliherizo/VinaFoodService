package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.identite.api.dto.SessionDemonstrationReponse;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-02 ter sur la chaîne de sécurité réelle : profils proposés sans jeton, session ouverte acceptée par l'API (tenant : identité
 * seule, permissions par les rôles ; plateforme : console), profil inconnu → 404 (ADR 0018).
 */
class SessionDemonstrationControllerTest extends IntegrationPostgres {

    private static final UUID TENANT = UUID.fromString("0f3c2b1a-0000-4000-8000-0000000000de");

    private String ouvrir(String profil) throws Exception {
        String reponse = mvc.perform(post("/api/v1/developpement/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"profil\": \"" + profil + "\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return "Bearer " + reponse.replaceAll(".*\"jeton\"\\s*:\\s*\"([^\"]+)\".*", "$1");
    }

    @Test
    void doitProposerLesProfilsSansJetonNiSujet() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/developpement/profils"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[0].code").value("tenant-test"))
                .andExpect(jsonPath("$[0].portee").value("locataire")).andExpect(jsonPath("$[0].libelles['en-CA']").value("Test user"))
                .andExpect(jsonPath("$[1].portee").value("plateforme")).andExpect(jsonPath("$[0].sujet").doesNotExist());
    }

    @Test
    void doitOuvrirUneSessionDeTenantAuthentifieeSansPermissionPropre() throws Exception {
        // Arrange
        Jetons.inscrire(TENANT);
        String jeton = ouvrir("tenant-test");

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitOuvrirUneSessionDeLaConsoleDeLaPlateforme() throws Exception {
        // Arrange
        String jeton = ouvrir("plateforme-test");

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/plateforme/locataires").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitRefuserUnProfilInconnu() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/developpement/sessions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"profil\": \"inconnu\"}"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("identite.demonstration.profil-inconnu"));
    }

    @Test
    void doitTairLeJetonDansLaRepresentationTextuelle() {
        // Act
        String texte = new SessionDemonstrationReponse("jeton-secret", Instant.parse("2026-11-13T20:00:00Z")).toString();

        // Assert
        assertThat(texte).doesNotContain("jeton-secret").contains("2026-11-13T20:00:00Z");
    }
}
