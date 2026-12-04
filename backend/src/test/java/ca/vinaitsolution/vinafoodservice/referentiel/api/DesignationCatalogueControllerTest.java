package ca.vinaitsolution.vinafoodservice.referentiel.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Désignation, par le tenant, du catalogue d'un rôle (ST-13 bis, ADR 0005) sur PostgreSQL réel : désigner, retirer, refuser un
 * catalogue d'ailleurs, refuser sans la permission d'administrer.
 */
class DesignationCatalogueControllerTest extends IntegrationPostgres {

    private static final String DESIGNATIONS = "/api/v1/referentiels/designations";
    private static final String ROLE = "menu.type-repas";
    private static final String TYPES_REPAS = "{\"code\": \"types-repas-maison\", \"libelles\": {\"fr-CA\": \"Types de repas\"}}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "referentiel.lire", "referentiel.administrer");

    @Autowired
    private DesignationsCatalogues designations;

    @Test
    void doitDesignerLeCatalogueDuRole() throws Exception {
        // Arrange
        String catalogue = catalogueCree();

        // Act
        ResultActions reponse = designer(administrateur, "\"" + catalogue + "\"");

        // Assert
        reponse.andExpect(status().isNoContent());
        assertThat(designations.designe(new LocataireId(locataire), ROLE)).contains(UUID.fromString(catalogue));
    }

    @Test
    void doitRetirerLaDesignationSansCatalogue() throws Exception {
        // Arrange
        designer(administrateur, "\"" + catalogueCree() + "\"").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = designer(administrateur, "null");

        // Assert
        reponse.andExpect(status().isNoContent());
        assertThat(designations.designe(new LocataireId(locataire), ROLE)).isEmpty();
    }

    @Test
    void doitRefuserParChampUnCatalogueInconnuDuTenant() throws Exception {
        // Act
        ResultActions reponse = designer(administrateur, "\"" + UUID.randomUUID() + "\"");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("catalogueId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.designation.catalogue-inconnu"));
    }

    @Test
    void doitRefuserSansLaPermissionDAdministrer() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(locataire, "referentiel.lire");

        // Act
        ResultActions reponse = designer(lecteur, "null");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String catalogueCree() throws Exception {
        return CatalogueControllerTest.idCree(mvc.perform(post(CatalogueControllerTest.CATALOGUES)
                .header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(TYPES_REPAS)));
    }

    private ResultActions designer(String jeton, String catalogue) throws Exception {
        return mvc.perform(post(DESIGNATIONS).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\": \"" + ROLE + "\", \"catalogueId\": " + catalogue + "}"));
    }
}
