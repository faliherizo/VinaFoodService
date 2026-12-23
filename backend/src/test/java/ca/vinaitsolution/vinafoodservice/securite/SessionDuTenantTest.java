package ca.vinaitsolution.vinafoodservice.securite;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Routes ouvertes à toute session d'un tenant, sans permission (VF-84, ADR 0004, 0011) : le jeton de la console de la plateforme,
 * valide mais sans tenant, y est refusé en 403 comme sur toute route de tenant, et non plus en erreur interne (500) faute de tenant
 * à lire.
 */
class SessionDuTenantTest extends IntegrationPostgres {

    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer");

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
        "GET, /api/v1/configuration/session",
        "GET, /api/v1/configuration/aides/recettes",
        "GET, /api/v1/connexion/session",
        "POST, /api/v1/connexion/invitation",
        "GET, /api/v1/pilotage/tableau-de-bord",
        "GET, /api/v1/pilotage/alertes",
        "POST, /api/v1/pilotage/alertes/accuses",
        "GET, /api/v1/pilotage/alertes/abonnements/moi",
        "PUT, /api/v1/pilotage/alertes/abonnements/moi",
        "GET, /api/v1/pilotage/alertes/avis",
        "GET, /api/v1/pilotage/alertes/avis/non-lus",
        "GET, /api/v1/pilotage/alertes/avis/non-lus/flux",
        "POST, /api/v1/pilotage/alertes/avis/3f1c2b7e-8d4a-4e2f-9b6c-1a2d3e4f5a6b/lecture",
        "GET, /api/v1/pilotage/alertes/avis/canal",
        "PUT, /api/v1/pilotage/alertes/avis/canal"
    })
    void doitRefuserLeJetonDeLaPlateformeSurUneRouteDeSessionDuTenant(String methode, String chemin) throws Exception {
        // Act
        ResultActions reponse = mvc.perform(request(HttpMethod.valueOf(methode), chemin)
                .header(HttpHeaders.AUTHORIZATION, operateur).contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        reponse.andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("commun.securite.acces-refuse"))
                .andExpect(jsonPath("$.instance").value(startsWith("urn:vinafood:requete:")));
    }

    @Test
    void doitServirLaSessionDUnTenantSansPermission() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/configuration/session")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.fromString("5d0c3a9e-84b1-4f6a-a2c7-9e1b0f3d6a24"))));

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitServirLeCompteAuJetonDeLaPlateforme() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/connexion/compte").header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estRattache").value(true));
    }

    @Test
    void doitExigerUnJetonSurUneRouteDeSessionDuTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/pilotage/alertes/avis/non-lus"));

        // Assert
        reponse.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("commun.securite.non-authentifie"));
    }
}
