package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure;

import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** VF-00b de bout en bout sur PostgreSQL : le tenant inscrit naît avec le gabarit (CA-1, CA-4, CA-5), ou n'est pas inscrit (CA-3). */
class GabaritInscriptionTest extends IntegrationPostgres {

    private static final String LOCATAIRES = "/api/v1/plateforme/locataires";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String OPERATRICE = "operatrice-gabarit";

    @Test
    void doitDonnerAuTenantInscritLesVingtTroisCataloguesDuGabarit() throws Exception {
        // Arrange
        UUID tenant = inscrire(LocataireFabrique.codeUnique());

        // Act
        ResultActions reponse = mvc.perform(get(CATALOGUES).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(tenant, "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(23)))
                .andExpect(jsonPath("$[*].code", hasItem("type-repas")))
                .andExpect(jsonPath("$[?(@.code == 'type-repas')].libelles.en-CA").value("Meal types"));
    }

    @Test
    void doitProposerLesValeursInitialesDansLOrdreDuGabarit() throws Exception {
        // Arrange
        UUID tenant = inscrire(LocataireFabrique.codeUnique());
        String jeton = Jetons.porteur(tenant, "referentiel.lire");
        String repas = identifiant(jeton, "type-repas");

        // Act
        ResultActions reponse = mvc.perform(get(CATALOGUES + "/" + repas + "/valeurs").header(HttpHeaders.AUTHORIZATION, jeton));

        // Assert
        String corps = reponse.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> codes = JsonPath.read(corps, "$.elements[*].code");
        List<Integer> ordres = JsonPath.read(corps, "$.elements[*].ordre");
        assertThat(codes).containsExactly("DEJEUNER", "DINER", "SOUPER", "COLLATION_NUIT");
        assertThat(ordres).containsExactly(10, 20, 30, 40);
    }

    @Test
    void doitConsignerUneSeuleApplicationAuJournalDuTenantAvecLaVersionDuGabarit() throws Exception {
        // Act
        UUID tenant = inscrire(LocataireFabrique.codeUnique());

        // Assert
        List<Map<String, Object>> entrees = proprietaire().sql("SELECT domaine, acteur, objet "
                + "FROM audit.entree_journal_configuration WHERE locataire_id = :l").param("l", tenant).query().listOfRows();
        assertThat(entrees).singleElement().isEqualTo(Map.of("domaine", "referentiel.gabarit.appliquer", "acteur", OPERATRICE,
                "objet", "services-alimentaires@1"));
    }

    @Test
    void doitRendreLesCataloguesDuGabaritIntrouvablesDepuisUnAutreTenant() throws Exception {
        // Arrange
        UUID premier = inscrire(LocataireFabrique.codeUnique());
        UUID second = inscrire(LocataireFabrique.codeUnique());
        String repas = identifiant(Jetons.porteur(premier, "referentiel.lire"), "type-repas");

        // Act
        ResultActions reponse = mvc.perform(get(CATALOGUES + "/" + repas).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteur(second, "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitLaisserLeTenantRenommerUnCatalogueDuGabarit() throws Exception {
        // Arrange
        UUID tenant = inscrire(LocataireFabrique.codeUnique());
        String jeton = Jetons.porteur(tenant, "referentiel.lire", "referentiel.administrer");
        String repas = identifiant(jeton, "type-repas");

        // Act
        ResultActions reponse = mvc.perform(put(CATALOGUES + "/" + repas).header(HttpHeaders.AUTHORIZATION, jeton)
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON)
                .content("{\"libelles\": {\"fr-CA\": \"Repas servis\", \"en-CA\": \"Meals served\"}}"));

        // Assert
        reponse.andExpect(status().isNoContent());
    }

    @Test
    void doitLaisserLeTenantAjouterUneValeurAUnCatalogueDuGabarit() throws Exception {
        // Arrange
        UUID tenant = inscrire(LocataireFabrique.codeUnique());
        String jeton = Jetons.porteur(tenant, "referentiel.lire", "referentiel.administrer");
        String repas = identifiant(jeton, "type-repas");

        // Act
        ResultActions reponse = mvc.perform(post(CATALOGUES + "/" + repas + "/valeurs").header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"BRUNCH\", \"libelles\": {\"fr-CA\": \"Brunch\", \"en-CA\": \"Brunch\"}, \"ordre\": 15}"));

        // Assert
        reponse.andExpect(status().isCreated());
    }

    /** CA-3 : un gabarit configuré introuvable annule l'inscription entière. */
    @Nested
    @TestPropertySource(properties = "vinafood.referentiel.gabarit=inexistant")
    class GabaritIntrouvable {

        @Test
        void doitNePasInscrireLeTenant() throws Exception {
            // Arrange
            String code = LocataireFabrique.codeUnique();

            // Act
            ResultActions reponse = envoyer(code);

            // Assert
            reponse.andExpect(status().isInternalServerError());
            assertThat(proprietaire().sql("SELECT count(*) FROM locataire.locataire WHERE code = :c").param("c", code)
                    .query(Long.class).single()).isZero();
        }
    }

    private UUID inscrire(String code) throws Exception {
        String corps = envoyer(code).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(corps, "$.id"));
    }

    private ResultActions envoyer(String code) throws Exception {
        return mvc.perform(post(LOCATAIRES).header(HttpHeaders.AUTHORIZATION, Jetons.porteurPlateformeSujet(OPERATRICE,
                        "plateforme.locataires.administrer")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"" + code + "\", \"nom\": \"Camps du Nord\", \"languesActives\": [\"fr-CA\", \"en-CA\"], "
                        + "\"fuseauHoraire\": \"America/Toronto\", \"administrateurInitial\": \"admin@camps-nord\"}"));
    }

    private String identifiant(String jeton, String code) throws Exception {
        String corps = mvc.perform(get(CATALOGUES).header(HttpHeaders.AUTHORIZATION, jeton)).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(corps, "$[?(@.code == '" + code + "')].id");
        return ids.getFirst();
    }
}
