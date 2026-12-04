package ca.vinaitsolution.vinafoodservice.organisation.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lecture et modification d'un site sous verrou optimiste, fermeture et affectations, sur PostgreSQL réel (VF-01d). */
class EditionInstallationControllerTest extends IntegrationPostgres {

    private static final String INSTALLATIONS = "/api/v1/installations";
    private static final String CAMP = "{\"code\": \"CAMP-NORD\", \"nom\": \"Camp du lac Nord\", \"activeDu\": \"2020-01-01\"}";
    private static final String REGLAGE = "{\"nom\": \"Camp du lac\", \"fuseau\": \"America/Vancouver\", \"capacite\": 80}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "organisation.lire", "organisation.administrer");

    @Test
    void doitLireLeSiteAvecSaVersionEnETag() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/" + site).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.id").value(site))
                .andExpect(jsonPath("$.code").value("CAMP-NORD"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void doitModifierLeSiteSurLaVersionLueEtRendreLaSuivante() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));

        // Act
        ResultActions reponse = modifier(site, "\"0\"", REGLAGE);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        mvc.perform(get(INSTALLATIONS + "/" + site).header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.code").value("CAMP-NORD"))
                .andExpect(jsonPath("$.nom").value("Camp du lac"))
                .andExpect(jsonPath("$.fuseau").value("America/Vancouver"))
                .andExpect(jsonPath("$.capacite").value(80))
                .andExpect(jsonPath("$.regionId").doesNotExist());
    }

    @Test
    void doitConsignerLaModificationAuJournalDeConfiguration() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));
        modifier(site, "\"0\"", REGLAGE).andExpect(status().isNoContent());

        // Act
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND objet = ? AND domaine = 'organisation.installation.modifier'")
                .param(locataire).param(site).query(Long.class).single();

        // Assert
        assertThat(consignees).isEqualTo(1L);
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepasseeEnNommantLAuteur() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));
        modifier(site, "\"0\"", REGLAGE).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = modifier(site, "\"0\"", "{\"nom\": \"Autre nom\", \"fuseau\": \"America/Toronto\"}");

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").isNotEmpty())
                .andExpect(jsonPath("$.modifieLe").isNotEmpty());
    }

    @Test
    void doitExigerLaVersionLue() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));

        // Act
        ResultActions reponse = mvc.perform(put(INSTALLATIONS + "/" + site).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(REGLAGE));

        // Assert
        reponse.andExpect(status().isPreconditionRequired())
                .andExpect(jsonPath("$.code").value("commun.conflit.version-requise"));
    }

    @Test
    void doitRapporterLesChampsInvalides() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));

        // Act
        ResultActions reponse = modifier(site, "\"0\"", "{\"nom\": \"C\", \"fuseau\": \"UTC\", \"capacite\": 0}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("nom"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("fuseau"))
                .andExpect(jsonPath("$.erreurs[2].champ").value("capacite"));
    }

    @Test
    void doitRendreIntrouvableLeSiteDUnAutreTenant() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));
        String autre = Jetons.porteur(UUID.randomUUID(), "organisation.lire", "organisation.administrer");

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/" + site).header(HttpHeaders.AUTHORIZATION, autre));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLaModificationSansLaPermissionDAdministrer() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));

        // Act
        ResultActions reponse = mvc.perform(put(INSTALLATIONS + "/" + site)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.lire"))
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON).content(REGLAGE));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserDeModifierUnSiteFerme() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));
        post(INSTALLATIONS + "/" + site + "/fermeture", "{\"date\": \"2027-03-31\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = modifier(site, "\"1\"", REGLAGE);

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("organisation.installation.fermee"));
    }

    @Test
    void doitTerminerLesAffectationsOuvertesALaFermetureDuSite() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));
        String prestataire = idCree(post("/api/v1/organisations-partenaires",
                "{\"code\": \"BOREALE\", \"nom\": \"Cuisine boréale\", \"nature\": \"PRESTATAIRE\"}"));
        String affectations = "/api/v1/organisations-partenaires/" + prestataire + "/affectations";
        idCree(post(affectations, "{\"installationId\": \"" + site + "\", \"debut\": \"2026-01-01\"}"));

        // Act
        ResultActions reponse = post(INSTALLATIONS + "/" + site + "/fermeture", "{\"date\": \"2027-03-31\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(get(affectations).header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(jsonPath("$[0].fin").value("2027-03-31"));
    }

    @Test
    void doitRefuserUneFermetureQuUneAffectationDepasse() throws Exception {
        // Arrange
        String site = idCree(post(INSTALLATIONS, CAMP));
        String prestataire = idCree(post("/api/v1/organisations-partenaires",
                "{\"code\": \"BOREALE\", \"nom\": \"Cuisine boréale\", \"nature\": \"PRESTATAIRE\"}"));
        idCree(post("/api/v1/organisations-partenaires/" + prestataire + "/affectations",
                "{\"installationId\": \"" + site + "\", \"debut\": \"2026-01-01\", \"fin\": \"2027-06-01\"}"));

        // Act
        ResultActions reponse = post(INSTALLATIONS + "/" + site + "/fermeture", "{\"date\": \"2027-03-31\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("organisation.installation.affectations-au-dela"));
    }

    private ResultActions modifier(String site, String version, String corps) throws Exception {
        return mvc.perform(put(INSTALLATIONS + "/" + site).header(HttpHeaders.AUTHORIZATION, administrateur)
                .header(HttpHeaders.IF_MATCH, version).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions post(String chemin, String corps) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(chemin)
                .header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
