package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Administration de la fédération du tenant (ENF-08 à ENF-10, ADR 0111) : jeton SCIM, rôles des groupes provisionnés et second facteur
 * exigé pour l'administration, de bout en bout sur PostgreSQL réel.
 */
class FederationAdministrationControllerTest extends IntegrationPostgres {

    private static final String SCIM = "/api/v1/acces/scim";
    private static final String PROTECTION = "/api/v1/acces/protection-administration";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer");
    private final String administrateurMfa = Jetons.porteurAvecPreuves(locataire, List.of("pwd", "mfa"), "identite.lire",
            "identite.administrer");
    private final String lecteur = Jetons.porteur(locataire, "identite.lire");

    @Test
    void doitEmettreUnJetonSCIMUneSeuleFoisSansMiseEnCache() throws Exception {
        // Arrange
        lire(administrateur, SCIM).andExpect(status().isOk()).andExpect(jsonPath("$.actif").value(false));

        // Act
        ResultActions reponse = mvc.perform(post(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.jeton").value(matchesPattern(locataire + "\\.[A-Za-z0-9_-]{43}")));
        lire(administrateur, SCIM).andExpect(jsonPath("$.actif").value(true)).andExpect(jsonPath("$.jeton").doesNotExist());
    }

    @Test
    void doitJournaliserLEmissionSansJamaisLeSecret() throws Exception {
        // Arrange
        String jeton = JsonPath.read(mvc.perform(post(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.jeton");
        String secret = jeton.substring(jeton.indexOf('.') + 1);

        // Act
        long divulgations = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration j WHERE j.locataire_id = ? "
                + "AND j::text LIKE ?").params(locataire, "%" + secret + "%").query(Long.class).single();

        // Assert
        assertThat(divulgations).isZero();
        assertThat(proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine = 'identite.jeton-scim.emettre'").params(locataire).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void doitRevoquerLeJetonSCIM() throws Exception {
        // Arrange
        mvc.perform(post(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(delete(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(administrateur, SCIM).andExpect(jsonPath("$.actif").value(false));
    }

    @Test
    void doitReserverLEmissionALAdministration() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, lecteur));

        // Assert
        reponse.andExpect(status().isForbidden());
        lire(lecteur, SCIM).andExpect(status().isOk());
    }

    @Test
    void doitListerLesGroupesProvisionnesDuTenantSeulement() throws Exception {
        // Act
        ResultActions reponse = lire(administrateur, "/api/v1/acces/groupes-provisionnes?page=1&taille=20");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRendre404PourLesRolesDUnGroupeInconnu() throws Exception {
        // Act
        ResultActions reponse = ecrire(put("/api/v1/acces/groupes-provisionnes/" + UUID.randomUUID() + "/roles"), administrateur,
                "{\"roleIds\": []}");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitLireLaProtectionParDefaut() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, PROTECTION);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.secondFacteurExige").value(false))
                .andExpect(jsonPath("$.preuve").value("mfa"));
    }

    @Test
    void doitRefuserDExigerLeSecondFacteurDepuisUneSessionSansPreuve() throws Exception {
        // Act
        ResultActions reponse = ecrire(put(PROTECTION), administrateur, "{\"secondFacteurExige\": true, \"preuve\": \"mfa\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("identite.protection.second-facteur-requis"));
        lire(administrateur, PROTECTION).andExpect(jsonPath("$.secondFacteurExige").value(false));
    }

    @Test
    void doitRetirerLAdministrationAuxSessionsSansSecondFacteur() throws Exception {
        // Arrange
        ecrire(put(PROTECTION), administrateurMfa, "{\"secondFacteurExige\": true, \"preuve\": \"c1\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(post(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isForbidden());
        lire(administrateur, PROTECTION).andExpect(status().isForbidden());
        lire(administrateurMfa, PROTECTION).andExpect(status().isOk()).andExpect(jsonPath("$.secondFacteurExige").value(true))
                .andExpect(jsonPath("$.preuve").value("c1"));
        mvc.perform(post(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, administrateurMfa)).andExpect(status().isCreated());
    }

    @Test
    void doitRefuserUnePreuveMalFormee() throws Exception {
        // Act
        ResultActions reponse = ecrire(put(PROTECTION), administrateurMfa, "{\"secondFacteurExige\": false, \"preuve\": \"deux mots\"}");

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitIsolerLaProtectionDUnAutreTenant() throws Exception {
        // Arrange
        ecrire(put(PROTECTION), administrateurMfa, "{\"secondFacteurExige\": true, \"preuve\": \"mfa\"}").andExpect(status().isNoContent());
        String voisin = Jetons.porteur(UUID.randomUUID(), "identite.lire", "identite.administrer");

        // Act
        ResultActions reponse = lire(voisin, PROTECTION);

        // Assert
        reponse.andExpect(jsonPath("$.secondFacteurExige").value(false));
        mvc.perform(post(SCIM + "/jeton").header(HttpHeaders.AUTHORIZATION, voisin)).andExpect(status().isCreated());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions ecrire(MockHttpServletRequestBuilder requete, String jeton,
                                 String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
