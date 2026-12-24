package ca.vinaitsolution.vinafoodservice.menu.api;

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

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Coûts des menus de bout en bout sur PostgreSQL réel (VF-89, EF-11, ADR 0204) : variante servie d'un gabarit composée, tracée et
 * chiffrée au coût de sa variante ; variantes servables des mets ; stratégie du coût par convive du tenant, sous verrou optimiste.
 * Le gabarit et ses prix viennent du jeu d'essai de VF-88 (« Sauté de protéines », poulet remplaçable par du lait).
 */
class CoutsMenusControllerTest extends IntegrationPostgres {

    private static final String CYCLES = "/api/v1/menu/cycles";
    private static final String PARAMETRES = "/api/v1/menu/parametres-cout";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String SI_CORRESPOND = "If-Match";

    private CoutJeuEssai jeu;
    private String auteur;
    private String configuratrice;
    private String diner;

    @BeforeEach
    void preparerLeTenant() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer().gabarit();
        auteur = Jetons.porteur(jeu.locataire, "menu.lire", "menu.ecrire", "referentiel.lire", "referentiel.administrer");
        configuratrice = Jetons.porteur(jeu.locataire, "menu.lire", "menu.configurer", "cout.lire");
        diner = typesRepas();
    }

    @Test
    void doitComposerUnRepasAvecLaVarianteServieEtLaRelireEtLaTracer() throws Exception {
        // Arrange
        String cycle = cycle();

        // Act
        ResultActions reponse = composer(cycle, variante(jeu.lait));

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(jsonPath("$.repas[0].variantes[0].recetteId").value(jeu.gabarit.toString()))
                .andExpect(jsonPath("$.repas[0].variantes[0].substitutions[0].rang").value(1))
                .andExpect(jsonPath("$.repas[0].variantes[0].substitutions[0].denreeId").value(jeu.lait.toString()));
        envoyer(get(CYCLES + "/" + cycle + "/modifications"), auteur).andExpect(jsonPath("$.elements[0].variantesAvant", hasSize(0)))
                .andExpect(jsonPath("$.elements[0].variantesApres[0].substitutions[0].denreeId").value(jeu.lait.toString()));
    }

    @Test
    void doitRefuserUneVarianteQueLaVersionActiveNePrevoitPas() throws Exception {
        // Arrange
        String cycle = cycle();

        // Act
        ResultActions reponse = composer(cycle, variante(UUID.randomUUID()));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("variantes[0].substitutions"))
                .andExpect(jsonPath("$.erreurs[0].code").value("menu.variante.non-prevue"));
    }

    @Test
    void doitChiffrerLeMetsServiEnVarianteAuCoutDeSaVariante() throws Exception {
        // Arrange
        String cycle = cycle();
        composer(cycle, variante(jeu.lait)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/cout-previsionnel?date=2026-12-04"), configuratrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.cout").value(0.27)).andExpect(jsonPath("$.estPartiel").value(false))
                .andExpect(jsonPath("$.regle").value("parts-egales")).andExpect(jsonPath("$.facteurs.strategie").value("parts-egales"))
                .andExpect(jsonPath("$.facteurs.repasPartsEgales").value(1))
                .andExpect(jsonPath("$.jours[0].repas[0].ponderation").value("PARTS_EGALES"))
                .andExpect(jsonPath("$.jours[0].repas[0].choix[0].substitutions[0].denreeId").value(jeu.lait.toString()))
                .andExpect(jsonPath("$.jours[0].repas[0].choix[0].part").value(1.0))
                .andExpect(jsonPath("$.jours[0].repas[0].choix[0].cause").value(nullValue()))
                .andExpect(jsonPath("$.mets[0].substitutions[0].rang").value(1));
    }

    @Test
    void doitChiffrerLaCompositionPrevueSansVariante() throws Exception {
        // Arrange
        String cycle = cycle();
        composer(cycle, "{\"jour\": 1, \"typeRepasId\": \"" + diner + "\", \"choix\": [\"" + jeu.gabarit + "\"]}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(CYCLES + "/" + cycle + "/cout-previsionnel?date=2026-12-04"), configuratrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.jours[0].repas[0].choix[0].substitutions", hasSize(0)))
                .andExpect(jsonPath("$.mets[0].substitutions", hasSize(0)));
    }

    @Test
    void doitRendreLesGabaritsParmiLesMetsDemandes() throws Exception {
        // Act
        ResultActions reponse = envoyer(get("/api/v1/menu/mets/variantes?recetteId=" + jeu.saute + "&recetteId=" + jeu.gabarit), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].recetteId").value(jeu.gabarit.toString())).andExpect(jsonPath("$[0].version").value(1))
                .andExpect(jsonPath("$[0].composantes[0].rang").value(1))
                .andExpect(jsonPath("$[0].composantes[0].prevue.id").value(jeu.poulet.toString()))
                .andExpect(jsonPath("$[0].composantes[0].substituts[*].id", hasItem(jeu.lait.toString())));
    }

    @Test
    void doitRefuserUneSelectionDeMetsVide() throws Exception {
        // Act
        ResultActions reponse = envoyer(get("/api/v1/menu/mets/variantes"), auteur);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("recetteId"));
    }

    @Test
    void doitLireLesPartsEgalesALaVersionZeroPourUnTenantQuiNARienFixe() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(PARAMETRES), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.strategie").value("parts-egales")).andExpect(jsonPath("$.appliquee").value("parts-egales"))
                .andExpect(jsonPath("$.strategies", contains("parts-egales", "popularite-observee")));
    }

    @Test
    void doitRetenirLaPopulariteEtRevenirAuxPartsEgalesPourUnRepasSansPopularite() throws Exception {
        // Arrange
        String cycle = cycle();
        composer(cycle, variante(jeu.lait)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(put(PARAMETRES).header(SI_CORRESPOND, "\"0\""), configuratrice,
                "{\"strategie\": \"popularite-observee\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(PARAMETRES), auteur).andExpect(jsonPath("$.strategie").value("popularite-observee"))
                .andExpect(jsonPath("$.version").value(1));
        envoyer(get(CYCLES + "/" + cycle + "/cout-previsionnel?date=2026-12-04"), configuratrice)
                .andExpect(jsonPath("$.regle").value("popularite-observee"))
                .andExpect(jsonPath("$.jours[0].repas[0].ponderation").value("PARTS_EGALES"))
                .andExpect(jsonPath("$.facteurs.repasPartsEgales").value(1)).andExpect(jsonPath("$.facteurs.repasParPopularite").value(0));
    }

    @Test
    void doitExigerLaVersionLue() throws Exception {
        // Act
        ResultActions sansVersion = envoyer(put(PARAMETRES), configuratrice, "{\"strategie\": \"parts-egales\"}");

        // Assert
        sansVersion.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUneVersionDepassee() throws Exception {
        // Arrange
        envoyer(put(PARAMETRES).header(SI_CORRESPOND, "\"0\""), configuratrice, "{\"strategie\": \"popularite-observee\"}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions depassee = envoyer(put(PARAMETRES).header(SI_CORRESPOND, "\"0\""), configuratrice, "{\"strategie\": \"parts-egales\"}");

        // Assert
        depassee.andExpect(status().isConflict());
    }

    @Test
    void doitRefuserUneStrategieInconnue() throws Exception {
        // Act
        ResultActions inconnue = envoyer(put(PARAMETRES).header(SI_CORRESPOND, "\"0\""), configuratrice, "{\"strategie\": \"au-hasard\"}");

        // Assert
        inconnue.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("strategie"))
                .andExpect(jsonPath("$.erreurs[0].code").value("menu.parametres-cout.strategie-inconnue"));
    }

    @Test
    void doitRefuserLaStrategieSansPermissionDeConfigurer() throws Exception {
        // Act
        ResultActions sansPermission = envoyer(put(PARAMETRES).header(SI_CORRESPOND, "\"0\""), auteur, "{\"strategie\": \"parts-egales\"}");

        // Assert
        sansPermission.andExpect(status().isForbidden());
    }

    @Test
    void doitIsolerLesParametresDuCoutParTenant() throws Exception {
        // Arrange
        envoyer(put(PARAMETRES).header(SI_CORRESPOND, "\"0\""), configuratrice, "{\"strategie\": \"popularite-observee\"}")
                .andExpect(status().isNoContent());
        String autreTenant = Jetons.porteur(new CoutJeuEssai(proprietaire()).preparer().locataire, "menu.lire");

        // Act
        ResultActions reponse = envoyer(get(PARAMETRES), autreTenant);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.strategie").value("parts-egales"))
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""));
    }

    private String variante(UUID denree) {
        return "{\"jour\": 1, \"typeRepasId\": \"" + diner + "\", \"choix\": [\"" + jeu.gabarit + "\"], \"variantes\": [{\"recetteId\": \""
                + jeu.gabarit + "\", \"substitutions\": [{\"rang\": 1, \"denreeId\": \"" + denree + "\"}]}]}";
    }

    private String cycle() throws Exception {
        return idCree(envoyer(post(CYCLES), auteur, "{\"siteId\": \"" + jeu.site + "\", \"nom\": \"Cycle d'essai\", \"dureeJours\": 7, "
                + "\"debut\": \"2026-11-30\"}"));
    }

    /** Désigne le catalogue des types de repas ; rend le dîner. */
    private String typesRepas() throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), auteur, "{\"code\": \"menu-types-repas\", \"libelles\": "
                + "{\"fr-CA\": \"Catalogue d'essai\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), auteur, "{\"code\": \"DINER\", \"libelles\": "
                + "{\"fr-CA\": \"DINER\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), auteur, "{\"role\": \"menu.types-repas\", \"catalogueId\": \"" + catalogue
                + "\"}").andExpect(status().isNoContent());
        return valeur;
    }

    private ResultActions composer(String cycle, String corps) throws Exception {
        return envoyer(put(CYCLES + "/" + cycle + "/repas").header(SI_CORRESPOND, "\"0\""), auteur, corps);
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
