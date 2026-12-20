package ca.vinaitsolution.vinafoodservice.configuration.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.jayway.jsonpath.JsonPath;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-06 a de bout en bout : session adaptée aux permissions (CA-1), composition du tenant dans l'ordre (CA-2), refus (CA-3),
 * tenants isolés (CA-T), journalisation de la composition (MT-05) ; profils par rôle versionnés et journalisés (VF-52).
 */
class ConfigurationControllerTest extends IntegrationPostgres {

    private static final String TABLEAU = "/api/v1/configuration/tableau-de-bord";
    private static final String SESSION = "/api/v1/configuration/session";
    private static final String PROFILS = TABLEAU + "/profils";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "configuration.administrer", "audit.configuration.lire",
            "approvisionnement.lire", "menu.lire");
    private final String chef = Jetons.porteur(locataire, "prevision.lire", "catalogue.lire");

    @Test
    void doitAdapterLaSessionAuxPermissions() throws Exception {
        // Act
        ResultActions reponse = lire(chef, SESSION);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.permissions", hasSize(2)))
                .andExpect(jsonPath("$.permissions[0]").value("catalogue.lire"))
                .andExpect(jsonPath("$.indicateurs", hasSize(1))).andExpect(jsonPath("$.indicateurs[0]").value("PRESENCES_PREVUES"));
    }

    @Test
    void doitAfficherLaCompositionDuTenantDansLOrdreEtLaJournaliser() throws Exception {
        // Act
        envoyer(administrateur, TABLEAU, "{\"indicateurs\": [\"COMMANDES_A_VALIDER\", \"CYCLES_EN_VALIDATION\", \"VALEUR_INVENTAIRE\"]}").andExpect(status().isNoContent());

        // Assert
        lire(administrateur, SESSION).andExpect(jsonPath("$.indicateurs[0]").value("COMMANDES_A_VALIDER"))
                .andExpect(jsonPath("$.indicateurs[1]").value("CYCLES_EN_VALIDATION")).andExpect(jsonPath("$.indicateurs", hasSize(2)));
        lire(administrateur, TABLEAU).andExpect(jsonPath("$.estParDefaut").value(false)).andExpect(jsonPath("$.disponibles", hasSize(10)));
        lire(administrateur, "/api/v1/audit/configuration?famille=configuration.tableau-de-bord").andExpect(jsonPath("$.total").value(1));
        lire(Jetons.porteur(UUID.randomUUID(), "configuration.administrer"), TABLEAU).andExpect(jsonPath("$.estParDefaut").value(true));
    }

    @Test
    void doitRefuserUneCompositionInvalideOuNonAutorisee() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, TABLEAU, "{\"indicateurs\": [\"CYCLES_EN_VALIDATION\", \"INCONNU\"]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("indicateurs"));
        envoyer(administrateur, TABLEAU, "{}").andExpect(status().isBadRequest());
        envoyer(chef, TABLEAU, "{\"indicateurs\": [\"CYCLES_EN_VALIDATION\"]}").andExpect(status().isForbidden());
        lire(chef, TABLEAU).andExpect(status().isForbidden());
    }

    @Test
    void doitComposerLeTableauDuProfilDuRoleVersionneEtJournalise() throws Exception {
        // Arrange
        String roleDuChef = roleDe("prevision.lire", "catalogue.lire");
        String corps = "{\"nom\": \"Terrain\", \"priorite\": 2, \"roles\": [\"" + roleDuChef
                + "\"], \"indicateurs\": [\"CYCLES_EN_VALIDATION\", \"PRESENCES_PREVUES\", \"BUDGET\"]}";

        // Act
        ResultActions creation = envoyer(administrateur, PROFILS, corps);

        // Assert
        creation.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""));
        String id = JsonPath.read(creation.andReturn().getResponse().getContentAsString(), "$.id");
        lire(chef, SESSION).andExpect(jsonPath("$.indicateurs", hasSize(1))).andExpect(jsonPath("$.indicateurs[0]").value("PRESENCES_PREVUES"));
        lire(administrateur, TABLEAU).andExpect(jsonPath("$.profils", hasSize(1))).andExpect(jsonPath("$.profils[0].nom").value("Terrain"))
                .andExpect(jsonPath("$.profils[0].version").value(0)).andExpect(jsonPath("$.profils[0].roles[0]").value(roleDuChef))
                .andExpect(jsonPath("$.roles[?(@.id == '" + roleDuChef + "')]", hasSize(1)));
        remplacer(id, "\"0\"", corps.replace("Terrain", "Terrain du nord")).andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        remplacer(id, "\"0\"", corps).andExpect(status().isConflict());
        remplacer(id, null, corps).andExpect(status().isPreconditionRequired());
        envoyer(administrateur, PROFILS, corps.replace("Terrain", "Autre")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("roles[0]"));
        lire(administrateur, "/api/v1/audit/configuration?famille=configuration.tableau-de-bord-profil").andExpect(jsonPath("$.total").value(2));
        envoyer(administrateur, PROFILS + "/" + id + "/retrait", "{}").andExpect(status().isNoContent());
        envoyer(administrateur, PROFILS + "/" + id + "/retrait", "{}").andExpect(status().isNotFound());
        lire(chef, SESSION).andExpect(jsonPath("$.indicateurs[0]").value("PRESENCES_PREVUES"));
    }

    @Test
    void doitRefuserUnProfilInvalideNonAutoriseOuDUnAutreTenant() throws Exception {
        // Arrange
        String corps = "{\"nom\": \"Direction\", \"priorite\": 1, \"roles\": [], \"indicateurs\": [\"ALERTES\"]}";
        String id = JsonPath.read(envoyer(administrateur, PROFILS, corps).andReturn().getResponse().getContentAsString(), "$.id");

        // Act
        ResultActions invalide = envoyer(administrateur, PROFILS, "{\"nom\": \"\", \"roles\": [\"x\"], \"indicateurs\": []}");

        // Assert
        invalide.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ", contains("nom", "priorite", "roles[0]", "indicateurs")));
        envoyer(administrateur, PROFILS, corps).andExpect(status().isConflict());
        envoyer(chef, PROFILS, corps).andExpect(status().isForbidden());
        mvc.perform(put(PROFILS + "/" + id).header(HttpHeaders.AUTHORIZATION, chef).header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaType.APPLICATION_JSON).content(corps)).andExpect(status().isForbidden());
        String ailleurs = Jetons.porteur(UUID.randomUUID(), "configuration.administrer");
        mvc.perform(put(PROFILS + "/" + id).header(HttpHeaders.AUTHORIZATION, ailleurs).header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaType.APPLICATION_JSON).content(corps)).andExpect(status().isNotFound());
        envoyer(ailleurs, PROFILS + "/" + id + "/retrait", "{}").andExpect(status().isNotFound());
    }

    private ResultActions remplacer(String id, String version, String corps) throws Exception {
        MockHttpServletRequestBuilder requete = put(PROFILS + "/" + id).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(version == null ? requete : requete.header(HttpHeaders.IF_MATCH, version));
    }

    /** Rôle de test que l'outillage des jetons attribue au sujet de ces permissions. */
    private String roleDe(String... permissions) {
        return proprietaire().sql("SELECT id::text FROM identite.role WHERE locataire_id = :l AND code = :c")
                .param("l", locataire).param("c", "r-" + Jetons.sujet(permissions).substring(5)).query(String.class).single();
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
