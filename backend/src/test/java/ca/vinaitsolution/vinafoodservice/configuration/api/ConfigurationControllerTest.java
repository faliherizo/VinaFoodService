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
 * MT-06 a de bout en bout : session adaptée aux permissions (CA-1), composition du tenant dans l'ordre (CA-2), refus (CA-3),
 * tenants isolés (CA-T), journalisation de la composition (MT-05).
 */
class ConfigurationControllerTest extends IntegrationPostgres {

    private static final String TABLEAU = "/api/v1/configuration/tableau-de-bord";
    private static final String SESSION = "/api/v1/configuration/session";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "configuration.administrer", "audit.configuration.lire",
            "integration.lire", "eclosion.lire");
    private final String microbiologiste = Jetons.porteur(locataire, "surveillance.lire", "laboratoire.lire");

    @Test
    void doitAdapterLaSessionAuxPermissions() throws Exception {
        // Act
        ResultActions reponse = lire(microbiologiste, SESSION);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.permissions", hasSize(2)))
                .andExpect(jsonPath("$.permissions[0]").value("laboratoire.lire"))
                .andExpect(jsonPath("$.indicateurs", hasSize(1))).andExpect(jsonPath("$.indicateurs[0]").value("CAS_SUIVIS"));
    }

    @Test
    void doitAfficherLaCompositionDuTenantDansLOrdreEtLaJournaliser() throws Exception {
        // Act
        envoyer(administrateur, TABLEAU, "{\"indicateurs\": [\"EXCEPTIONS\", \"SIGNAUX\", \"CAS_SUIVIS\"]}").andExpect(status().isNoContent());

        // Assert
        lire(administrateur, SESSION).andExpect(jsonPath("$.indicateurs[0]").value("EXCEPTIONS"))
                .andExpect(jsonPath("$.indicateurs[1]").value("SIGNAUX")).andExpect(jsonPath("$.indicateurs", hasSize(2)));
        lire(administrateur, TABLEAU).andExpect(jsonPath("$.estParDefaut").value(false)).andExpect(jsonPath("$.disponibles", hasSize(7)));
        lire(administrateur, "/api/v1/audit/configuration?famille=configuration.tableau-de-bord").andExpect(jsonPath("$.total").value(1));
        lire(Jetons.porteur(UUID.randomUUID(), "configuration.administrer"), TABLEAU).andExpect(jsonPath("$.estParDefaut").value(true));
    }

    @Test
    void doitRefuserUneCompositionInvalideOuNonAutorisee() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, TABLEAU, "{\"indicateurs\": [\"SIGNAUX\", \"INCONNU\"]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("indicateurs"));
        envoyer(administrateur, TABLEAU, "{}").andExpect(status().isBadRequest());
        envoyer(microbiologiste, TABLEAU, "{\"indicateurs\": [\"SIGNAUX\"]}").andExpect(status().isForbidden());
        lire(microbiologiste, TABLEAU).andExpect(status().isForbidden());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
