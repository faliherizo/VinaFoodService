package ca.vinaitsolution.vinafoodservice.configuration.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Formulaires du tenant (MT-06 b) de bout en bout sur PostgreSQL réel : création en brouillon, version suivante, publication par une
 * autre personne que l'auteure (règle 3), contrôle par champ, permissions distinctes de la rédaction et de la publication.
 */
class FormulaireControllerTest extends IntegrationPostgres {

    private static final String FORMULAIRES = "/api/v1/configuration/formulaires";
    private static final String CHAMPS = "[{\"code\": \"note\", \"libelles\": {\"fr-CA\": \"Note\"}, \"type\": \"TEXTE\", \"estObligatoire\": true,"
            + " \"longueurMaximale\": 500}, {\"code\": \"duree\", \"libelles\": {\"fr-CA\": \"Durée (jours)\"}, \"type\": \"NOMBRE\","
            + " \"minimum\": 0, \"maximum\": 90}]";

    private final UUID locataire = UUID.randomUUID();
    private final String auteure = Jetons.porteur(locataire, "configuration.administrer");
    private final String approbatrice = Jetons.porteur(locataire, "configuration.formulaire.publier");

    @Test
    void doitCreerRedigerPuisPublierParUneAutrePersonne() throws Exception {
        // Arrange
        String id = creer("{\"code\": \"suivi-atb\", \"libelles\": {\"fr-CA\": \"Suivi ATB\"}, \"champs\": " + CHAMPS + "}");
        envoyer(auteure, FORMULAIRES + "/" + id + "/brouillon", "{\"champs\": " + CHAMPS + "}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(approbatrice, FORMULAIRES + "/" + id + "/publication", "");

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(get(FORMULAIRES).header(HttpHeaders.AUTHORIZATION, auteure)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("suivi-atb"))
                .andExpect(jsonPath("$[0].libelles.fr-CA").value("Suivi ATB"))
                .andExpect(jsonPath("$[0].versions[0].champs[0].type").value("TEXTE"))
                .andExpect(jsonPath("$[0].versions[0].champs[0].estObligatoire").value(true))
                .andExpect(jsonPath("$[0].versions[0].champs[0].longueurMaximale").value(500))
                .andExpect(jsonPath("$[0].versions[0].champs[1].maximum").value(90))
                .andExpect(jsonPath("$[0].versions[0].champs[1].catalogueId").value(nullValue()))
                .andExpect(jsonPath("$[0].versions[0].redigePar").isNotEmpty())
                .andExpect(jsonPath("$[0].versions[0].publiePar").isNotEmpty());
    }

    @Test
    void doitRefuserChaqueChampInvalideSansRienCreer() throws Exception {
        // Act
        ResultActions reponse = envoyer(auteure, FORMULAIRES, "{\"code\": \"vide\", \"champs\": [null, {\"code\": \"x\", \"type\": \"INCONNU\"}]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs").isNotEmpty());
        mvc.perform(get(FORMULAIRES).header(HttpHeaders.AUTHORIZATION, auteure)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitReserverLaPublicationASaPermission() throws Exception {
        // Arrange
        String id = creer("{\"code\": \"reserve\", \"libelles\": {\"fr-CA\": \"Réservé\"}, \"champs\": " + CHAMPS + "}");

        // Act
        ResultActions reponse = envoyer(auteure, FORMULAIRES + "/" + id + "/publication", "");

        // Assert
        reponse.andExpect(status().isForbidden());
        envoyer(approbatrice, FORMULAIRES, "{}").andExpect(status().isForbidden());
    }

    private String creer(String corps) throws Exception {
        String reponse = envoyer(auteure, FORMULAIRES, corps).andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
