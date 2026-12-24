package ca.vinaitsolution.vinafoodservice.cout.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Coût de revient de bout en bout sur PostgreSQL réel (VF-06, EF-08, EF-10, EF-12) : offre retenue parmi les fournisseurs du site,
 * un seul arrondi, coût partiel, intervalles, bornes versionnées, portée et isolement des tenants.
 */
class CoutRecettesControllerTest extends IntegrationPostgres {

    private static final String COUTS = "/api/v1/couts";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private CoutJeuEssai jeu;
    private String conseillere;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        conseillere = Jetons.porteur(jeu.locataire, "cout.lire", "cout.ecrire", "referentiel.lire", "referentiel.administrer");
    }

    @Test
    void doitChiffrerAuPrixLeMoinsCherDesFournisseursDuSiteEnUnSeulArrondi() throws Exception {
        // Act
        ResultActions reponse = couts("&date=" + CoutJeuEssai.JOUR, conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[*].nom").value(contains("Pouding", "Poulet à la crème", "Sauté")))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.elements[2].cout").value(7.86))
                .andExpect(jsonPath("$.elements[2].coutParPortion").value(0.79))
                .andExpect(jsonPath("$.elements[2].portions").value(10))
                .andExpect(jsonPath("$.elements[2].version").value(1))
                .andExpect(jsonPath("$.elements[2].estPartiel").value(false))
                .andExpect(jsonPath("$.elements[2].intervalle").value(nullValue()))
                .andExpect(jsonPath("$.elements[2].lignes[0].cout").value(7.46))
                .andExpect(jsonPath("$.elements[2].lignes[0].quantite").value(1.5))
                .andExpect(jsonPath("$.elements[2].lignes[0].uniteId").value(jeu.kg.toString()))
                .andExpect(jsonPath("$.elements[2].lignes[0].offre.fournisseur").value("Distribution Nord"))
                .andExpect(jsonPath("$.elements[2].lignes[0].offre.articleId").value(jeu.pouletNord.toString()))
                .andExpect(jsonPath("$.elements[2].lignes[0].offre.prix").value(89.5))
                .andExpect(jsonPath("$.elements[2].lignes[0].offre.coutUnitaire").value(4.9722))
                .andExpect(jsonPath("$.elements[2].lignes[1].quantite").value(0.3))
                .andExpect(jsonPath("$.elements[2].lignes[1].cout").value(0.4));
    }

    @Test
    void doitSignalerUnCoutPartielSansJamaisCompterUnIngredientSansPrixAZero() throws Exception {
        // Act
        ResultActions reponse = couts("&date=" + CoutJeuEssai.JOUR, conseillere);

        // Assert
        reponse.andExpect(jsonPath("$.elements[1].estPartiel").value(true))
                .andExpect(jsonPath("$.elements[1].cout").value(8.13))
                .andExpect(jsonPath("$.elements[1].lignes[2].denree").value("Farine tout usage"))
                .andExpect(jsonPath("$.elements[1].lignes[2].cause").value("SANS_PRIX"))
                .andExpect(jsonPath("$.elements[1].lignes[2].cout").value(nullValue()))
                .andExpect(jsonPath("$.elements[1].lignes[2].offre").value(nullValue()))
                .andExpect(jsonPath("$.elements[0].lignes[0].cause").value("SANS_CONVERSION"))
                .andExpect(jsonPath("$.elements[0].lignes[0].quantite").value(nullValue()))
                .andExpect(jsonPath("$.elements[0].lignes[0].offre.fournisseur").value("Distribution Nord"));
    }

    @Test
    void doitLireLesPrixEnVigueurALaDateDemandee() throws Exception {
        // Act
        ResultActions reponse = couts("&date=" + CoutJeuEssai.APRES_HAUSSE + "&typePlatId=" + jeu.casserole, conseillere);

        // Assert
        reponse.andExpect(jsonPath("$.elements[*].nom").value(contains("Poulet à la crème", "Sauté")))
                .andExpect(jsonPath("$.elements[1].cout").value(8.06))
                .andExpect(jsonPath("$.elements[1].lignes[1].offre.prix").value(32.0));
    }

    @Test
    void doitClasserSelonLesBornesDuTypeDePlatSaufUnCoutPartiel() throws Exception {
        // Arrange
        String casserole = typePlatDesigne();
        borner(casserole, "\"0\"", "0.70", "1.20").andExpect(status().isNoContent());
        recetteDuType(casserole);

        // Act
        ResultActions reponse = couts("&date=" + CoutJeuEssai.JOUR + "&typePlatId=" + casserole, conseillere);

        // Assert
        reponse.andExpect(jsonPath("$.elements[*].nom").value(contains("Poulet à la crème", "Sauté")))
                .andExpect(jsonPath("$.elements[0].intervalle").value(nullValue()))
                .andExpect(jsonPath("$.elements[1].intervalle").value("NEUTRE"));
    }

    @Test
    void doitListerLesFournisseursDuSiteParNom() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(COUTS + "/sites/" + jeu.site + "/fournisseurs?date=" + CoutJeuEssai.JOUR), conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nom").value(contains("Aliments Sud", "Distribution Nord")))
                .andExpect(jsonPath("$[0].id").value(jeu.sud.toString()));
    }

    @Test
    void doitRendreUneListeVidePourUnSiteSansContrat() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(COUTS + "/sites/" + jeu.siteSansContrat + "/fournisseurs"), conseillere);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitRendre404PourLesCoutsDUnSiteHorsDeLaPortee() throws Exception {
        // Act
        ResultActions reponse = couts("", Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "cout.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.site.introuvable"));
    }

    @Test
    void doitRendre404PourLesFournisseursDUnSiteHorsDeLaPortee() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(COUTS + "/sites/" + jeu.site + "/fournisseurs"),
                Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "cout.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.site.introuvable"));
    }

    @Test
    void doitRendre404PourUnSiteInconnuDuTenantMemeAToutLeTenant() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(COUTS + "/recettes?siteId=" + UUID.randomUUID()), conseillere);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.site.introuvable"));
    }

    @Test
    void doitRendre404PourLeSiteDUnAutreTenant() throws Exception {
        // Arrange
        CoutJeuEssai autreTenant = new CoutJeuEssai(proprietaire()).preparer();

        // Act
        ResultActions reponse = envoyer(get(COUTS + "/sites/" + autreTenant.site + "/fournisseurs"), conseillere);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("cout.site.introuvable"));
    }

    @Test
    void doitLireLesCoutsDeSonSitePourUnChefDeSite() throws Exception {
        // Arrange
        String chef = Jetons.porteurLimite(jeu.locataire, jeu.site, "cout.lire");

        // Act
        ResultActions reponse = couts("&taille=1", chef);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements", hasSize(1))).andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void doitRefuserUneLectureSansSite() throws Exception {
        // Act
        ResultActions sansSite = envoyer(get(COUTS + "/recettes"), conseillere);

        // Assert
        sansSite.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("siteId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("cout.site.requis"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"&date=04-12-2026", "&taille=101"})
    void doitRefuserUneDateIllisibleOuUneTailleHorsBornes(String parametres) throws Exception {
        // Act
        ResultActions reponse = couts(parametres, conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserLesCoutsSansLaPermission() throws Exception {
        // Act
        ResultActions reponse = couts("", Jetons.porteur(jeu.locataire, "recette.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRemplacerLesBornesSurLaVersionLue() throws Exception {
        // Arrange
        String casserole = typePlatDesigne();
        borner(casserole, "\"0\"", "0.70", "1.20").andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions remplacement = borner(casserole, "\"1\"", "0.75", "1.25");

        // Assert
        remplacement.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
    }

    @Test
    void doitListerLesBornesRemplaceesAvecLeurVersion() throws Exception {
        // Arrange
        String casserole = typePlatDesigne();
        borner(casserole, "\"0\"", "0.70", "1.20").andExpect(status().isNoContent());
        borner(casserole, "\"1\"", "0.75", "1.25").andExpect(status().isNoContent());

        // Act
        ResultActions liste = envoyer(get(COUTS + "/intervalles"), conseillere);

        // Assert
        liste.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].typePlatId").value(casserole))
                .andExpect(jsonPath("$[0].borneBasse").value(0.75))
                .andExpect(jsonPath("$[0].borneHaute").value(1.25))
                .andExpect(jsonPath("$[0].devise").value("CAD"))
                .andExpect(jsonPath("$[0].version").value(2));
    }

    @Test
    void doitRefuserDesBornesInvalidesParChamp() throws Exception {
        // Arrange
        String casserole = typePlatDesigne();

        // Act
        ResultActions reponse = borner(casserole, "\"0\"", "1.20", "0.70");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("borneHaute"))
                .andExpect(jsonPath("$.erreurs[0].code").value("cout.bornes.ordre"));
    }

    @Test
    void doitRefuserEnUneFoisUnCorpsVideSurUnTypeInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(COUTS + "/intervalles/" + UUID.randomUUID()).header(HttpHeaders.IF_MATCH, "\"0\""),
                conseillere, "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(3)))
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("typePlatId", "borneBasse", "borneHaute")));
    }

    @Test
    void doitRefuserUnTypeDePlatQuiNEstPasEnVigueur() throws Exception {
        // Act
        ResultActions reponse = borner(UUID.randomUUID().toString(), "\"0\"", "0.70", "1.20");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("typePlatId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("cout.bornes.type-plat-inconnu"));
    }

    @Test
    void doitRefuserUneVersionLueDepassee() throws Exception {
        // Arrange
        String casserole = typePlatDesigne();
        borner(casserole, "\"0\"", "0.70", "1.20").andExpect(status().isNoContent());

        // Act
        ResultActions depassee = borner(casserole, "\"0\"", "0.80", "1.30");

        // Assert
        depassee.andExpect(status().isConflict());
    }

    @Test
    void doitExigerLaVersionLue() throws Exception {
        // Arrange
        String casserole = typePlatDesigne();

        // Act
        ResultActions sansVersion = envoyer(put(COUTS + "/intervalles/" + casserole), conseillere,
                "{\"borneBasse\": 1, \"borneHaute\": 2}");

        // Assert
        sansVersion.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitReserverLesBornesAUneEcritureSurToutLeTenant() throws Exception {
        // Arrange
        String casserole = typePlatDesigne();
        String chef = Jetons.porteurLimite(jeu.locataire, jeu.site, "cout.lire", "cout.ecrire");

        // Act
        ResultActions reponse = envoyer(put(COUTS + "/intervalles/" + casserole).header(HttpHeaders.IF_MATCH, "\"0\""), chef,
                "{\"borneBasse\": 0.70, \"borneHaute\": 1.20}");

        // Assert
        reponse.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("cout.bornes.hors-portee"));
    }

    @Test
    void doitIsolerLesBornesDesAutresTenants() throws Exception {
        // Arrange
        borner(typePlatDesigne(), "\"0\"", "0.70", "1.20").andExpect(status().isNoContent());
        UUID autre = UUID.randomUUID();

        // Act
        ResultActions reponse = envoyer(get(COUTS + "/intervalles"), Jetons.porteur(autre, "cout.lire"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    private ResultActions couts(String parametres, String jeton) throws Exception {
        return envoyer(get(COUTS + "/recettes?siteId=" + jeu.site + parametres), jeton);
    }

    private ResultActions borner(String typePlat, String version, String basse, String haute) throws Exception {
        return envoyer(put(COUTS + "/intervalles/" + typePlat).header(HttpHeaders.IF_MATCH, version), conseillere,
                "{\"borneBasse\": " + basse + ", \"borneHaute\": " + haute + "}");
    }

    /** Type de plat « CASSEROLE » d'un catalogue désigné pour le bottin ; rend son identifiant. */
    private String typePlatDesigne() throws Exception {
        String catalogue = JsonPath.read(envoyer(post(CATALOGUES), conseillere,
                "{\"code\": \"types-plat\", \"libelles\": {\"fr-CA\": \"Types de plat\"}}").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
        String valeur = JsonPath.read(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), conseillere,
                "{\"code\": \"CASSEROLE\", \"libelles\": {\"fr-CA\": \"Casserole\"}, \"effetDu\": \"2026-01-01\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        envoyer(post("/api/v1/referentiels/designations"), conseillere, "{\"role\": \"recette.types-plat\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().isNoContent());
        return valeur;
    }

    /** Range « Sauté » et « Poulet à la crème » sous ce type de plat. */
    private void recetteDuType(String typePlat) {
        proprietaire().sql("UPDATE recette.recette SET type_plat_id = :type WHERE locataire_id = :t AND type_plat_id = :ancien")
                .param("type", UUID.fromString(typePlat)).param("t", jeu.locataire).param("ancien", jeu.casserole).update();
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
