package ca.vinaitsolution.vinafoodservice.organisation.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Régions de bout en bout sur PostgreSQL réel (VF-01a, CA-1, CA-5, CA-6). */
class RegionControllerTest extends IntegrationPostgres {

    private static final String REGIONS = "/api/v1/regions";
    private static final String NORD = "{\"code\": \"NORD\", \"nom\": \"Région Nord\"}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "organisation.lire", "organisation.administrer");

    @Test
    void doitListerLesRegionsParCode() throws Exception {
        // Arrange
        String nord = idCree(creer(NORD, administrateur));
        String est = idCree(creer("{\"code\": \"EST\", \"nom\": \"Région Est\"}", administrateur));

        // Act
        ResultActions reponse = mvc.perform(get(REGIONS).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(contains(est, nord)))
                .andExpect(jsonPath("$[1].code").value("NORD"))
                .andExpect(jsonPath("$[1].nom").value("Région Nord"));
    }

    @Test
    void doitIndiquerLEmplacementDeLaRegionCreee() throws Exception {
        // Act
        ResultActions reponse = creer(NORD, administrateur);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                REGIONS + "/" + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitRefuserUnCodeDeRegionDejaUtilise() throws Exception {
        // Arrange
        creer(NORD, administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = creer(NORD, administrateur);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("organisation.region.code-deja-utilise"));
    }

    @Test
    void doitRapporterLesChampsInvalides() throws Exception {
        // Act
        ResultActions reponse = creer("{\"code\": \"nord\", \"nom\": \"N\"}", administrateur);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(contains("code", "nom")));
    }

    @Test
    void doitNeListerAucuneRegionDUnAutreTenant() throws Exception {
        // Arrange
        creer(NORD, administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(REGIONS)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "organisation.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitConsignerLaCreationAuJournalDeConfiguration() throws Exception {
        // Arrange
        creer(NORD, administrateur).andExpect(status().isCreated());

        // Act
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine = 'organisation.region.creer'").param(locataire).query(Long.class).single();

        // Assert
        assertThat(consignees).isEqualTo(1L);
    }

    @Test
    void doitRefuserLaCreationSansPermissionDAdministrer() throws Exception {
        // Act
        ResultActions reponse = creer(NORD, Jetons.porteur(locataire, "organisation.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaLectureSansPermission() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(REGIONS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions creer(String corps, String jeton) throws Exception {
        return mvc.perform(post(REGIONS).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
