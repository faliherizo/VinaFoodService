package ca.vinaitsolution.vinafoodservice.menu.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Menus composés selon la popularité, de bout en bout sur PostgreSQL réel (VF-17, EF-24) : la grille du cycle lit la popularité
 * prévue de chaque mets, et la règle {@code popularite-minimale} signale le mets délaissé. Le dîner du jour 1 offre le sauté
 * (casserole) et le pouding (dessert), servis 30 et 10 portions aux six derniers dîners.
 */
class PopulariteCycleControllerTest extends IntegrationPostgres {

    private static final String CYCLES = "/api/v1/menu/cycles";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private String auteur;
    private String cycle;
    private String diner;

    @BeforeEach
    void preparerLeCycle() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        auteur = Jetons.porteur(jeu.locataire, "menu.lire", "menu.ecrire", "menu.configurer", "referentiel.lire",
                "referentiel.administrer");
        diner = valeurDesignee("menu.types-repas", "DINER");
        for (int jours = 1; jours <= 6; jours++) {
            servir(horloge.aujourdhui().minusDays(jours), jeu.saute, 30);
            servir(horloge.aujourdhui().minusDays(jours), jeu.pouding, 10);
        }
        cycle = idCree(envoyer(post(CYCLES), auteur, "{\"siteId\": \"" + jeu.site + "\", \"nom\": \"Cycle d'essai\", \"dureeJours\": 7, "
                + "\"debut\": \"" + horloge.aujourdhui() + "\"}"));
        envoyer(put(CYCLES + "/" + cycle + "/repas").header("If-Match", "\"0\""), auteur, "{\"jour\": 1, \"typeRepasId\": \"" + diner
                + "\", \"choix\": [\"" + jeu.saute + "\", \"" + jeu.pouding + "\"], \"motif\": \"Essai\"}").andExpect(status().isNoContent());
    }

    private void servir(LocalDate jour, UUID recette, int servies) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Mets', 100, 100, :servie, 'essai', now())
                """).param("t", jeu.locataire).param("s", jeu.site).param("jour", jour).param("repas", UUID.fromString(diner))
                .param("r", recette).param("servie", servies).update();
    }

    @Test
    void doitPrevoirLaPopulariteDeChaqueMetsDuRepasCompose() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/popularites"), auteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.repas", hasSize(1)))
                .andExpect(jsonPath("$.repas[0].jour").value(1))
                .andExpect(jsonPath("$.repas[0].estimee").value(true))
                .andExpect(jsonPath("$.repas[0].observations").value(6))
                .andExpect(jsonPath("$.repas[0].mets[0].recetteId").value(jeu.saute.toString()))
                .andExpect(jsonPath("$.repas[0].mets[0].popularite").value(75.0))
                .andExpect(jsonPath("$.repas[0].mets[1].popularite").value(25.0))
                .andExpect(jsonPath("$.repas[0].facteurs[0].source").value("AUTRES_CHOIX"));
    }

    @Test
    void doitSignalerAuControleLeMetsSousLaPopulariteMinimale() throws Exception {
        // Arrange
        envoyer(post("/api/v1/menu/regles"), auteur, "{\"strategie\": \"popularite-minimale\", \"parametres\": {\"seuil\": 30, "
                + "\"typesRepas\": [\"" + diner + "\"]}, \"severite\": \"AVERTISSEMENT\", \"estActive\": true}")
                .andExpect(status().isCreated());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/controles"), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.regles[0].strategie").value("popularite-minimale"))
                .andExpect(jsonPath("$.regles[0].violations", hasSize(1)))
                .andExpect(jsonPath("$.regles[0].violations[0].facteurs[1].code").value("popularitePrevue"))
                .andExpect(jsonPath("$.regles[0].violations[0].facteurs[1].valeur").value("25.0"));
    }

    @Test
    void doitRendreIntrouvableLaPopulariteDUnCycleDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/popularites"), Jetons.porteur(UUID.randomUUID(), "menu.lire"));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLaPopulariteDuCycleSansPermissionDeLire() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/popularites"), Jetons.porteur(jeu.locataire, "prevision.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), auteur, "{\"code\": \"" + role.replace('.', '-') + "\", \"libelles\": "
                + "{\"fr-CA\": \"Catalogue d'essai\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), auteur, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), auteur, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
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
