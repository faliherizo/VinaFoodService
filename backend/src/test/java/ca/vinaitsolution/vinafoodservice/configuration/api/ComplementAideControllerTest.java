package ca.vinaitsolution.vinafoodservice.configuration.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-11 de bout en bout sur PostgreSQL réel : complément défini par l'administration et lu par toute session (CA-4), lien
 * {@code javascript:} refusé sur son bloc (CA-5), écriture réservée, journal de configuration, tenants isolés (CA-T).
 */
class ComplementAideControllerTest extends IntegrationPostgres {

    private static final String AIDES = "/api/v1/configuration/aides";
    private static final String COMPLEMENT = "{\"blocs\": {\"fr-CA\": [{\"type\": \"PARAGRAPHE\", \"texte\": \"Joindre l'équipe d'antibiogouvernance au poste 1234.\"},"
            + " {\"type\": \"LIEN\", \"libelle\": \"Guide\", \"adresse\": \"/aide\"}]}}";

    private final UUID locataire = UUID.randomUUID();
    private final String administratrice = Jetons.porteur(locataire, "configuration.administrer", "audit.configuration.lire");
    private final String conseillere = Jetons.porteur(locataire, "surveillance.lire");

    @Test
    void doitMontrerAToutesLesSessionsLeComplementDefini() throws Exception {
        // Arrange
        definir(administratrice, "cas", COMPLEMENT).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(conseillere, AIDES + "/cas");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.cle").value("cas"))
                .andExpect(jsonPath("$.blocs['fr-CA'][0].texte").value("Joindre l'équipe d'antibiogouvernance au poste 1234."))
                .andExpect(jsonPath("$.blocs['fr-CA'][1].adresse").value("/aide"));
    }

    @Test
    void doitListerLesComplementsALAdministration() throws Exception {
        // Arrange
        definir(administratrice, "cas", COMPLEMENT).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(administratrice, AIDES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].cle").value("cas"));
    }

    @Test
    void doitJournaliserLaDefinitionCommeConfiguration() throws Exception {
        // Arrange
        definir(administratrice, "cas", COMPLEMENT).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(administratrice, "/api/v1/audit/configuration?famille=configuration.aide");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void neDoitPasMontrerLeComplementAUnAutreTenant() throws Exception {
        // Arrange
        definir(administratrice, "cas", COMPLEMENT).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "surveillance.lire"), AIDES + "/cas");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void neDoitPasLaisserUnAutreTenantRetirerLeComplement() throws Exception {
        // Arrange
        definir(administratrice, "cas", COMPLEMENT).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = retirer(Jetons.porteur(UUID.randomUUID(), "configuration.administrer"), "cas");

        // Assert
        reponse.andExpect(status().isNotFound());
        lire(conseillere, AIDES + "/cas").andExpect(status().isOk());
    }

    @Test
    void doitRefuserUnLienJavascriptSurSonBloc() throws Exception {
        // Act
        ResultActions reponse = definir(administratrice, "cas", "{\"blocs\": {\"fr-CA\": [{\"type\": \"LIEN\", \"libelle\": \"Voir\", "
                + "\"adresse\": \"javascript:alert(1)\"}]}}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("blocs.fr-CA[0].adresse"))
                .andExpect(jsonPath("$.erreurs[0].code").value("configuration.aide.lien-invalide"));
    }

    @Test
    void doitReserverLaDefinitionALAdministration() throws Exception {
        // Act
        ResultActions reponse = definir(conseillere, "cas", COMPLEMENT);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitReserverLaListeALAdministration() throws Exception {
        // Act
        ResultActions reponse = lire(conseillere, AIDES);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitReserverLeRetraitALAdministration() throws Exception {
        // Act
        ResultActions reponse = retirer(conseillere, "cas");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRetirerUnComplement() throws Exception {
        // Arrange
        definir(administratrice, "sejours", COMPLEMENT).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = retirer(administratrice, "sejours");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(conseillere, AIDES + "/sejours").andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLeRetraitDUnComplementAbsent() throws Exception {
        // Act
        ResultActions reponse = retirer(administratrice, "sejours");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    private ResultActions definir(String jeton, String cle, String corps) throws Exception {
        return mvc.perform(post(AIDES + "/" + cle).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private ResultActions retirer(String jeton, String cle) throws Exception {
        return mvc.perform(post(AIDES + "/" + cle + "/retrait").header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
