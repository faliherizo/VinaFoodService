package ca.vinaitsolution.vinafoodservice.traiteur.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Imputation des services de traiteur servis sur PostgreSQL réel (VF-48, ADR 0176) : paramètres versionnés, coût de revient sur la
 * demande servie, écriture {@code TRAITEUR} au journal de la finance après validation, une seule fois.
 */
class ImputationTraiteurControllerTest extends IntegrationPostgres {

    private static final String TRAITEUR = "/api/v1/traiteur";
    private static final String IMPUTATION = TRAITEUR + "/parametres/imputation";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final LocalDate service = LocalDate.now(ZoneOffset.UTC).plusDays(10);
    private CoutJeuEssai jeu;
    private String administrateur;
    private String resident;
    private String chef;
    private String lecteur;
    private String type;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        administrateur = Jetons.porteur(jeu.locataire, "traiteur.parametrer", "traiteur.lire", "referentiel.lire",
                "referentiel.administrer");
        resident = Jetons.porteur(jeu.locataire, "traiteur.demander");
        chef = Jetons.porteur(jeu.locataire, "traiteur.lire", "traiteur.examiner", "cout.lire");
        lecteur = Jetons.porteur(jeu.locataire, "traiteur.lire");
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  auteur, survenu_le)
                VALUES (:t, :id, :site, :farine, 'ENTREE', 25.000, :kg, 1.800000, 45.0000, 'essai', now() - interval '1 day')
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).param("site", jeu.site).param("farine", jeu.farine)
                .param("kg", jeu.kg).update();
    }

    @Test
    void doitRendreLesParametresParDefautALaVersionZero() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(IMPUTATION), lecteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.categorie").value("CONSOMMATION"))
                .andExpect(jsonPath("$.forfaits", hasSize(0)))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void doitRemplacerLesParametresSurLaVersionLueEtRefuserUneVersionDepassee() throws Exception {
        // Arrange
        type = valeurDesignee();

        // Act
        ResultActions reponse = envoyer(put(IMPUTATION).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, corps("ENGAGEMENT", "12.5"));

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(IMPUTATION), lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.categorie").value("ENGAGEMENT"))
                .andExpect(jsonPath("$.forfaits[0].typeTraiteurId").value(type))
                .andExpect(jsonPath("$.forfaits[0].montantParPersonne").value(12.5));
        envoyer(put(IMPUTATION).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, corps("AUCUNE", "1"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
        envoyer(put(IMPUTATION), administrateur, corps("AUCUNE", "1")).andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUneSaisieInvalideParChampEtUnLecteurSansLaPermission() throws Exception {
        // Arrange
        type = valeurDesignee();
        String invalide = "{\"categorie\": \"FACTURE\", \"forfaits\": [null, {\"typeTraiteurId\": \"" + type
                + "\", \"montantParPersonne\": -1}]}";

        // Act
        ResultActions reponse = envoyer(put(IMPUTATION).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, invalide);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(containsInAnyOrder("categorie", "forfaits[0].montantParPersonne")));
        envoyer(put(IMPUTATION).header(HttpHeaders.IF_MATCH, "\"0\""), lecteur, corps("AUCUNE", "1")).andExpect(status().isForbidden());
        envoyer(get(IMPUTATION), resident).andExpect(status().isForbidden());
    }

    @Test
    void doitImputerLeCoutDuServiceServiAuBudgetDuSiteUneSeuleFois() throws Exception {
        // Arrange
        type = valeurDesignee();
        envoyer(put(IMPUTATION).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, corps("CONSOMMATION", "2.5"))
                .andExpect(status().isNoContent());
        String id = accepter();

        // Act
        ResultActions reponse = envoyer(post(TRAITEUR + "/demandes/" + id + "/service"), chef);

        // Assert
        reponse.andExpect(status().isNoContent());
        String reference = "TRAITEUR-" + id.substring(0, 8).toUpperCase(Locale.ROOT);
        envoyer(get(TRAITEUR + "/demandes/" + id), chef).andExpect(status().isOk())
                .andExpect(jsonPath("$.coutService.reference").value(reference))
                .andExpect(jsonPath("$.coutService.categorie").value("CONSOMMATION"))
                .andExpect(jsonPath("$.coutService.valeurSorties").value(9.0))
                .andExpect(jsonPath("$.coutService.forfaitParPersonne").value(2.5))
                .andExpect(jsonPath("$.coutService.personnes").value(12))
                .andExpect(jsonPath("$.coutService.montant").value(39.0));
        assertThat(ecritures()).singleElement().satisfies(ecriture -> {
            assertThat(ecriture).containsEntry("source", "TRAITEUR").containsEntry("nature", "CHARGE_INTERNE")
                    .containsEntry("reference", reference).containsEntry("site_id", jeu.site)
                    .containsEntry("date_effet", Date.valueOf(LocalDate.now(ZoneOffset.UTC)));
            assertThat((BigDecimal) ecriture.get("montant")).isEqualByComparingTo("39.00");
        });
        envoyer(post(TRAITEUR + "/demandes/" + id + "/service"), chef).andExpect(status().isConflict());
        assertThat(ecritures()).hasSize(1);
    }

    @Test
    void doitMasquerLesMontantsAuLecteurSansLaLectureDesCouts() throws Exception {
        // Arrange
        type = valeurDesignee();
        String id = accepter();
        envoyer(post(TRAITEUR + "/demandes/" + id + "/service"), chef).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(TRAITEUR + "/demandes/" + id), lecteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.coutService.reference").value(startsWith("TRAITEUR-")))
                .andExpect(jsonPath("$.coutService.montant").value(nullValue()))
                .andExpect(jsonPath("$.coutService.valeurSorties").value(nullValue()));
    }

    @Test
    void doitPorterLeCoutAEngageOuNeRienImputerSelonLaCategorie() throws Exception {
        // Arrange
        type = valeurDesignee();
        envoyer(put(IMPUTATION).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, corps("ENGAGEMENT", "0"))
                .andExpect(status().isNoContent());
        String engagee = accepter();
        envoyer(post(TRAITEUR + "/demandes/" + engagee + "/service"), chef).andExpect(status().isNoContent());
        envoyer(put(IMPUTATION).header(HttpHeaders.IF_MATCH, "\"1\""), administrateur, corps("AUCUNE", "0"))
                .andExpect(status().isNoContent());
        String nonImputee = accepter();

        // Act
        envoyer(post(TRAITEUR + "/demandes/" + nonImputee + "/service"), chef).andExpect(status().isNoContent());

        // Assert
        assertThat(ecritures()).singleElement().satisfies(ecriture -> assertThat(ecriture).containsEntry("nature", "ENGAGEMENT"));
        envoyer(get(TRAITEUR + "/demandes/" + nonImputee), chef).andExpect(jsonPath("$.coutService.categorie").value("AUCUNE"))
                .andExpect(jsonPath("$.coutService.montant").value(9.0));
    }

    private String accepter() throws Exception {
        ResultActions depot = envoyer(post(TRAITEUR + "/demandes"), resident, "{\"siteId\": \"" + jeu.site + "\", \"typeTraiteurId\": \""
                + type + "\", \"date\": \"" + service + "\", \"heure\": \"12:00\", \"personnes\": 12, \"lieu\": \"Salle commune\"}")
                .andExpect(status().isCreated());
        String id = JsonPath.read(depot.andReturn().getResponse().getContentAsString(), "$.id");
        envoyer(post(TRAITEUR + "/demandes/" + id + "/decisions"), chef, "{\"decision\": \"ACCEPTER\", \"proposition\": [{\"nature\": "
                + "\"DENREE\", \"objetId\": \"" + jeu.farine + "\", \"quantite\": 5}]}").andExpect(status().isNoContent());
        return id;
    }

    private String corps(String categorie, String montant) {
        return "{\"categorie\": \"" + categorie + "\", \"forfaits\": [{\"typeTraiteurId\": \"" + type + "\", \"montantParPersonne\": "
                + montant + "}]}";
    }

    private List<Map<String, Object>> ecritures() {
        return proprietaire().sql("SELECT source, nature, reference, site_id, date_effet, montant FROM finance.ecriture "
                + "WHERE locataire_id = :t AND source = 'TRAITEUR'").param("t", jeu.locataire).query().listOfRows();
    }

    private String valeurDesignee() throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), administrateur, "{\"code\": \"traiteur-types\", \"libelles\": "
                + "{\"fr-CA\": \"Catalogue\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), administrateur, "{\"code\": \"BUFFET\", "
                + "\"libelles\": {\"fr-CA\": \"Buffet\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), administrateur, "{\"role\": \"traiteur.types\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().isNoContent());
        return valeur;
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
