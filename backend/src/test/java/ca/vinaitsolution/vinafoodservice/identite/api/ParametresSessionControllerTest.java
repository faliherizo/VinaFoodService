package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ST-25 sur la chaîne réelle : délai lu par toute session du tenant, défini par l'administrateur des accès (CA-1 à CA-4). */
class ParametresSessionControllerTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer");
    private final String sansDroit = Jetons.porteur(locataire, "patient.lire");

    private ResultActions definir(String jeton, String minutes) throws Exception {
        return mvc.perform(post("/api/v1/acces/session").header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"inactiviteMinutes\": " + minutes + "}"));
    }

    private ResultActions lire(String chemin, String jeton) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitAppliquerLeDelaiDefiniAToutesLesSessionsDuTenant() throws Exception {
        // Act
        ResultActions reponse = definir(administrateur, "45");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire("/api/v1/connexion/session", sansDroit).andExpect(status().isOk()).andExpect(jsonPath("$.inactiviteMinutes").value(45));
        lire("/api/v1/acces/session", administrateur).andExpect(jsonPath("$.inactiviteMinutes").value(45));
        lire("/api/v1/connexion/session", Jetons.porteur(UUID.randomUUID(), "patient.lire")).andExpect(jsonPath("$.inactiviteMinutes").value(30));
    }

    @Test
    void doitRefuserUnDelaiHorsBornes() throws Exception {
        // Act
        ResultActions reponse = definir(administrateur, "1000");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("inactiviteMinutes"));
    }

    @Test
    void doitReserverLaDefinitionAuxAdministrateursDesAcces() throws Exception {
        // Act
        ResultActions reponse = definir(sansDroit, "45");

        // Assert
        reponse.andExpect(status().isForbidden());
        lire("/api/v1/acces/session", sansDroit).andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserUneSessionDeLaConsoleDeLEditeur() throws Exception {
        // Act
        ResultActions reponse = lire("/api/v1/connexion/session", Jetons.porteurPlateforme("plateforme.locataires.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitDefinirEtRelireUneDureeAbsoluePlusStricte() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/acces/session").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactiviteMinutes\": 30, \"dureeAbsolueMinutes\": 120}"));

        // Assert
        reponse.andExpect(status().isNoContent());
        lire("/api/v1/acces/session", administrateur).andExpect(jsonPath("$.dureeAbsolueMinutes").value(120));
    }

    @Test
    void doitConserverLaDureeAbsolueQuandLeCorpsNeLaPortePas() throws Exception {
        // Arrange
        mvc.perform(post("/api/v1/acces/session").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactiviteMinutes\": 30, \"dureeAbsolueMinutes\": 120}"))
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = definir(administrateur, "45");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire("/api/v1/acces/session", administrateur).andExpect(jsonPath("$.inactiviteMinutes").value(45))
                .andExpect(jsonPath("$.dureeAbsolueMinutes").value(120));
    }

    @Test
    void doitSEnRemettreALaPlateformeSurUnNullExplicite() throws Exception {
        // Arrange
        mvc.perform(post("/api/v1/acces/session").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactiviteMinutes\": 30, \"dureeAbsolueMinutes\": 120}"))
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/acces/session").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactiviteMinutes\": 30, \"dureeAbsolueMinutes\": null}"));

        // Assert
        reponse.andExpect(status().isNoContent());
        lire("/api/v1/acces/session", administrateur).andExpect(jsonPath("$.dureeAbsolueMinutes").doesNotExist());
    }

    @Test
    void doitRefuserUneDureeAbsolueQuiNEstPasUnNombre() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/acces/session").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactiviteMinutes\": 30, \"dureeAbsolueMinutes\": \"deux heures\"}"));

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserUneDureeAbsolueHorsBornes() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/acces/session").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactiviteMinutes\": 30, \"dureeAbsolueMinutes\": 30}"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("dureeAbsolueMinutes"));
    }
}
