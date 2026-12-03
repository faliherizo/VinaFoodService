package ca.vinaitsolution.vinafoodservice.locataire.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-10 a sur la chaîne de sécurité réelle : module désactivé par la console → 403 sur ses routes et absent de la session de
 * l'utilisateur (CA-2) ; réactivé → accès rendu (CA-3) ; socle et inconnu refusés (CA-4) ; jeton de tenant refusé (CA-5). Le refus
 * d'une dépendance requise est éprouvé par {@code ModulesDomaineTest} : le socle n'a encore aucun module activable qui en dépende
 * d'un autre ; les modules du lot A apporteront le cas de bout en bout.
 */
class ModulesLocataireControllerTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();
    private final String utilisateur = Jetons.porteur(locataire, "notification.administrer", "organisation.lire");
    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer");

    private ResultActions definir(String inactifs) throws Exception {
        return mvc.perform(post("/api/v1/plateforme/locataires/" + locataire + "/modules").header(HttpHeaders.AUTHORIZATION, operateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactifs\": " + inactifs + "}"));
    }

    private ResultActions modules(UUID tenant) throws Exception {
        return mvc.perform(get("/api/v1/plateforme/locataires/" + tenant + "/modules").header(HttpHeaders.AUTHORIZATION, operateur));
    }

    @Test
    void doitListerLesModulesDuTenantAvecLeSocle() throws Exception {
        // Act
        ResultActions reponse = modules(locataire);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code == 'notification')].estActif").value(true))
                .andExpect(jsonPath("$[?(@.code == 'notification')].estSocle").value(false))
                .andExpect(jsonPath("$[?(@.code == 'identite')].estSocle").value(true));
    }

    @Test
    void doitNaitreAvecTousSesModulesActifs() throws Exception {
        // Act
        ResultActions reponse = modules(locataire);

        // Assert
        reponse.andExpect(jsonPath("$[?(@.estActif == false)]", empty()));
    }

    @Test
    void doitRefuserLesRoutesEtRetirerLeMenuDUnModuleDesactive() throws Exception {
        // Arrange
        definir("[\"notification\"]").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/notifications/destinataires").header(HttpHeaders.AUTHORIZATION, utilisateur));

        // Assert
        reponse.andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/configuration/session").header(HttpHeaders.AUTHORIZATION, utilisateur))
                .andExpect(jsonPath("$.permissions", not(hasItem("notification.administrer"))))
                .andExpect(jsonPath("$.permissions", hasItem("organisation.lire")));
    }

    @Test
    void doitRendreLAccesAUnModuleReactive() throws Exception {
        // Arrange
        definir("[\"notification\"]").andExpect(status().isNoContent());
        definir("[]").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/configuration/session").header(HttpHeaders.AUTHORIZATION, utilisateur));

        // Assert
        reponse.andExpect(jsonPath("$.permissions", hasItem("notification.administrer")));
    }

    @Test
    void doitRefuserUnModuleDuSocleEtUnModuleInconnu() throws Exception {
        // Act
        ResultActions reponse = definir("[\"identite\", \"inconnu\"]");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].code", hasItem("locataire.module-socle")))
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("locataire.module-inconnu")));
    }

    @Test
    void doitRefuserUnTenantInconnuEtUnJetonDeTenant() throws Exception {
        // Act
        ResultActions reponse = modules(UUID.randomUUID());

        // Assert
        reponse.andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/plateforme/locataires/" + locataire + "/modules").header(HttpHeaders.AUTHORIZATION, utilisateur))
                .andExpect(status().isForbidden());
    }
}
