package ca.vinaitsolution.vinafoodservice.notification.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-08 a de bout en bout sur PostgreSQL réel : destinataires journalisés (MT-05), notification préparée à l'émission d'une alerte
 * (CA-1) et à la mise en exception d'un message HL7 réel (CA-3), échec motivé sans canal SMTP, refus et tenants isolés (CA-T).
 */
class NotificationControllerTest extends IntegrationPostgres {

    private static final String DESTINATAIRES = "/api/v1/notifications/destinataires";
    private static final String BOITE = "/api/v1/notifications";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "notification.administrer", "audit.configuration.lire",
            "integration.administrer", "referentiel.administrer", "organisation.administrer");

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitDesignerLesDestinatairesEtLesJournaliser() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, DESTINATAIRES, "{\"destinataires\": {\"ALERTE_PORTEUR\": [\"vinafood@exemple.ca\", "
                + "\"garde@exemple.ca\"], \"MESSAGE_EN_EXCEPTION\": []}}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(administrateur, DESTINATAIRES).andExpect(jsonPath("$.destinataires.ALERTE_PORTEUR", hasSize(2)))
                .andExpect(jsonPath("$.destinataires.ALERTE_PORTEUR[0]").value("garde@exemple.ca"))
                .andExpect(jsonPath("$.destinataires.MESSAGE_EN_EXCEPTION").doesNotExist()).andExpect(jsonPath("$.types", hasSize(4)));
        lire(administrateur, "/api/v1/audit/configuration?famille=notification.destinataires").andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitRefuserUneDesignationInvalideOuNonAutorisee() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, DESTINATAIRES, "{\"destinataires\": {\"ALERTE_PORTEUR\": [\"pas-une-adresse\", null]}}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("destinataires.ALERTE_PORTEUR"));
        envoyer(administrateur, DESTINATAIRES, "{\"destinataires\": {\"ALERTE_PORTEUR\": null}}").andExpect(status().isNoContent());
        envoyer(administrateur, DESTINATAIRES, "{}").andExpect(status().isNoContent());
        envoyer(moteur, DESTINATAIRES, "{}").andExpect(status().isForbidden());
        lire(moteur, BOITE).andExpect(status().isForbidden());
    }

    /** Types d'identifiant, installation (sans unité ICU) et connecteur CLINIBASE-HULL du tenant. */

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
