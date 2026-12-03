package ca.vinaitsolution.vinafoodservice.portabilite.api;

import ca.vinaitsolution.vinafoodservice.portabilite.support.TenantExporte;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** MT-09 a de bout en bout : archive remise en flux après consignation (CA-1, CA-2, CA-4), motif exigé (CA-3), refus et isolation. */
class PortabiliteControllerTest extends IntegrationPostgres {

    private static final String EXPORTS = "/api/v1/portabilite/exports";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "portabilite.exporter");

    @Test
    void doitRemettreLArchiveApresAvoirConsigneLaDemande() throws Exception {
        // Arrange
        TenantExporte.preparer(mvc, locataire, "TREJ85041299");
        MvcResult demarre = demander(administrateur, "{\"motif\": \"Réversibilité de fin de contrat\"}").andReturn();

        // Act
        ResultActions reponse = mvc.perform(asyncDispatch(demarre));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/zip"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.startsWith("attachment; filename=\"export-vinafood-")));
        Map<String, byte[]> fichiers = TenantExporte.fichiers(reponse.andReturn().getResponse().getContentAsByteArray());
        assertThat(new String(fichiers.get("referentiel.catalogue.csv"), StandardCharsets.UTF_8)).contains("trej85041299");
        assertThat(fichiers).containsKeys("manifeste.json", "portabilite.export.csv");
        mvc.perform(get(EXPORTS).header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].motif").value("Réversibilité de fin de contrat"));
    }

    @Test
    void doitRefuserSansMotifSansRienConsigner() throws Exception {
        // Act
        ResultActions reponse = demander(administrateur, "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"));
        mvc.perform(get(EXPORTS).header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserSansPermission() throws Exception {
        // Act
        ResultActions reponse = demander(Jetons.porteur(locataire, "referentiel.lire"), "{\"motif\": \"Curiosité malvenue\"}");

        // Assert
        reponse.andExpect(status().isForbidden());
        mvc.perform(get(EXPORTS).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire"))).andExpect(status().isForbidden());
    }

    private ResultActions demander(String jeton, String corps) throws Exception {
        return mvc.perform(post(EXPORTS).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.parseMediaType("application/zip"), MediaType.APPLICATION_PROBLEM_JSON).content(corps));
    }
}
