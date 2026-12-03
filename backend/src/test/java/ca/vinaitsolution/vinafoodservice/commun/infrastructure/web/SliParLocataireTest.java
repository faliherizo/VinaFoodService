package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SLI par tenant (ST-12 b) : la requête d'un tenant est mesurée sous son étiquette et le gabarit de route (CA-1) ; les métriques ne
 * sont rendues qu'au jeton de plateforme muni de plateforme.sli.lire, avec les seaux des SLO (CA-2, CA-3) ; le plafond des gabarits
 * de route reste au-dessus du nombre de routes (sinon les routes suivantes ne seraient plus mesurées).
 */
class SliParLocataireTest extends IntegrationPostgres {

    private static final String METRIQUES = "/actuator/prometheus";
    private final UUID locataire = UUID.randomUUID();

    @Autowired
    private Environment environnement;

    @Test
    void doitMesurerLaRequeteDUnTenantSousSonEtiquetteEtLeGabaritDeRoute() throws Exception {
        // Arrange
        mvc.perform(get("/api/v1/notifications/destinataires").header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire,
                "notification.administrer"))).andExpect(status().isOk());

        // Act
        ResultActions metriques = mvc.perform(get(METRIQUES).header(HttpHeaders.AUTHORIZATION, Jetons.porteurPlateforme("plateforme.sli.lire")));

        // Assert
        metriques.andExpect(status().isOk())
                .andExpect(content().string(containsString("locataire=\"" + locataire + "\"")))
                .andExpect(content().string(containsString("uri=\"/api/v1/notifications/destinataires\"")))
                .andExpect(content().string(containsString("http_server_requests_seconds_bucket")))
                .andExpect(content().string(containsString("le=\"0.15\"")))
                .andExpect(content().string(not(containsString("eyJ"))));
    }

    @Test
    void doitTenirLePlafondDesGabaritsDeRouteAuDessusDuNombreDeRoutesDeLOpenApi() throws Exception {
        // Arrange
        int routes = JsonMapper.builder().build().readTree(Files.readString(Path.of("../docs/api/openapi.json"))).get("paths").size();

        // Act
        int plafond = environnement.getRequiredProperty("management.metrics.web.server.max-uri-tags", Integer.class);

        // Assert
        assertThat(plafond).isGreaterThan(routes + 50);
    }

    @Test
    void doitRefuserLesMetriquesAUnJetonDeTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(METRIQUES).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "notification.administrer")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLesMetriquesSansJetonOuSansLaPermission() throws Exception {
        // Act
        ResultActions anonyme = mvc.perform(get(METRIQUES));

        // Assert
        anonyme.andExpect(status().isUnauthorized());
        mvc.perform(get(METRIQUES).header(HttpHeaders.AUTHORIZATION, Jetons.porteurPlateforme("plateforme.locataires.lire")))
                .andExpect(status().isForbidden());
    }
}
