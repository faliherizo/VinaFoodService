package ca.vinaitsolution.vinafoodservice.catalogue.api;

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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Catalogue des denrées de bout en bout sur PostgreSQL réel (VF-02, EF-29, EF-30) : contrat, verrou optimiste, accès. */
class DenreesControllerTest extends IntegrationPostgres {

    private static final String DENREES = "/api/v1/catalogue/denrees";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final UUID locataire = UUID.randomUUID();
    private final String acheteur = Jetons.porteur(locataire, "catalogue.lire", "catalogue.ecrire", "referentiel.lire",
            "referentiel.administrer", "organisation.lire", "organisation.administrer");
    private String viandes;
    private String kg;
    private String caisse;
    private String lait;
    private String fournisseur;

    @BeforeEach
    void designerLesCataloguesEtInscrireUnFournisseur() throws Exception {
        viandes = designer("catalogue.categories", "categories-denrees", "VIANDES");
        String unites = catalogue("unites-mesure");
        kg = valeur(unites, "KG");
        caisse = valeur(unites, "CAISSE");
        designer("catalogue.unites", unites);
        lait = designer("catalogue.allergenes", "allergenes", "LAIT");
        fournisseur = idCree(envoyer(post("/api/v1/organisations-partenaires"), acheteur,
                "{\"code\": \"DIST\", \"nom\": \"Distribution Nord\", \"nature\": \"FOURNISSEUR\"}"));
        envoyer(post("/api/v1/organisations-partenaires"), acheteur,
                "{\"code\": \"BOREALE\", \"nom\": \"Cuisine boréale\", \"nature\": \"PRESTATAIRE\"}").andExpect(status().isCreated());
    }

    @Test
    void doitRendreLesListesDeChoixDesCataloguesDesignesEtLesSeulsFournisseurs() throws Exception {
        // Act
        ResultActions reponse = envoyer(get("/api/v1/catalogue/references"), acheteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[0].id").value(viandes))
                .andExpect(jsonPath("$.unites[*].code").value(contains("CAISSE", "KG")))
                .andExpect(jsonPath("$.allergenes[0].estEnVigueur").value(true))
                .andExpect(jsonPath("$.fournisseurs[*].code").value(contains("DIST")));
    }

    @Test
    void doitCreerUneDenreeEtEnIndiquerLaFicheAvecSaVersion() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = envoyer(get(DENREES + "/" + id), acheteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.code").value("PRO-0001"))
                .andExpect(jsonPath("$.unitePrincipaleId").value(kg))
                .andExpect(jsonPath("$.estActive").value(true))
                .andExpect(jsonPath("$.valeursNutritives").value(nullValue()))
                .andExpect(jsonPath("$.articles", hasSize(0)));
    }

    @Test
    void doitModifierLaFicheSurLaVersionLueEtRendreLaSuivante() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = modifier(id, "\"0\"", "{\"code\": \"PRO-0001\", \"nom\": \"Poulet entier\", \"categorieId\": \"" + viandes
                + "\", \"allergenes\": [{\"allergeneId\": \"" + lait + "\", \"presence\": \"TRACES\"}]}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(DENREES + "?allergeneId=" + lait), acheteur).andExpect(jsonPath("$.elements[0].allergenes[0].presence").value("TRACES"));
    }

    @Test
    void doitExigerLaVersionLueEtRefuserUneVersionDepassee() throws Exception {
        // Arrange
        String id = poulet();
        String corps = "{\"code\": \"PRO-0001\", \"nom\": \"Poulet\", \"categorieId\": \"" + viandes + "\", \"allergenes\": []}";
        modifier(id, "\"0\"", corps).andExpect(status().isNoContent());

        // Act
        ResultActions sansVersion = envoyer(put(DENREES + "/" + id), acheteur, corps);

        // Assert
        sansVersion.andExpect(status().isPreconditionRequired());
        modifier(id, "\"0\"", corps).andExpect(status().isConflict());
    }

    @Test
    void doitDefinirLesValeursNutritivesEtPublierLesPourcentagesDeLaNorme() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = envoyer(put(DENREES + "/" + id + "/valeurs-nutritives").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"base\": \"PORTION\", \"portion\": {\"valeur\": 250, \"uniteId\": \"" + kg + "\"}, \"source\": \"FCEN\", "
                        + "\"nutriments\": [{\"nutriment\": \"ENERGIE\", \"quantite\": 120}, {\"nutriment\": \"SODIUM\", \"quantite\": 1150}]}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(DENREES + "/" + id), acheteur)
                .andExpect(jsonPath("$.valeursNutritives.reference").value("SANTE_CANADA"))
                .andExpect(jsonPath("$.valeursNutritives.portion.valeur").value(250))
                .andExpect(jsonPath("$.valeursNutritives.nutriments[1].unite").value("MG"))
                .andExpect(jsonPath("$.valeursNutritives.nutriments[1].pourcentageValeurQuotidienne").value(50))
                .andExpect(jsonPath("$.valeursNutritives.nutriments[0].pourcentageValeurQuotidienne").value(nullValue()));
    }

    @Test
    void doitDefinirLesConversionsEtLesRendreSansZerosInutiles() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = envoyer(put(DENREES + "/" + id + "/conversions").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"conversions\": [{\"uniteId\": \"" + caisse + "\", \"facteur\": 18.000}]}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(DENREES + "/" + id), acheteur).andExpect(jsonPath("$.conversions[0].uniteId").value(caisse))
                .andExpect(jsonPath("$.conversions[0].facteur").value(18));
    }

    @Test
    void doitAjouterPuisRetirerUnArticleDuFournisseur() throws Exception {
        // Arrange
        String id = poulet();
        String article = idCree(article(id, "\"0\"").andExpect(header().string(HttpHeaders.ETAG, "\"1\"")));
        envoyer(get(DENREES), acheteur).andExpect(jsonPath("$.elements[0].nombreFournisseurs").value(1));

        // Act
        ResultActions reponse = envoyer(post(DENREES + "/" + id + "/articles/" + article + "/retrait").header(HttpHeaders.IF_MATCH, "\"1\""),
                acheteur);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        envoyer(get(DENREES + "/" + id), acheteur).andExpect(jsonPath("$.articles[0].estActif").value(false))
                .andExpect(jsonPath("$.articles[0].fournisseurId").value(fournisseur));
    }

    @Test
    void doitRefuserLeProduitDuFournisseurDejaReferenceParUneAutreDenree() throws Exception {
        // Arrange
        article(poulet(), "\"0\"");
        String lait2 = idCree(creer("LAI-0002"));

        // Act
        ResultActions reponse = article(lait2, "\"0\"");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("catalogue.article.deja-reference"));
    }

    @Test
    void doitRetirerLaDenreeDeLaListeSaufDemande() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = envoyer(post(DENREES + "/" + id + "/retrait").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur);

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(DENREES), acheteur).andExpect(jsonPath("$.total").value(0));
        envoyer(get(DENREES + "?inclureRetirees=true&recherche=poulet&page=1&taille=5"), acheteur)
                .andExpect(jsonPath("$.elements[0].estActive").value(false)).andExpect(jsonPath("$.taille").value(5));
    }

    @Test
    void doitNommerChaqueChampFautifALaCreation() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(DENREES), acheteur, "{\"code\": \"-\", \"nom\": \"x\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("code", "nom", "categorieId", "unitePrincipaleId")));
    }

    @Test
    void doitIgnorerLesElementsNulsDesListes() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = envoyer(put(DENREES + "/" + id + "/conversions").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"conversions\": [null]}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(DENREES + "/" + id), acheteur).andExpect(jsonPath("$.conversions", hasSize(0)));
    }

    @Test
    void doitAdmettreDesListesAbsentes() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = envoyer(put(DENREES + "/" + id + "/valeurs-nutritives").header(HttpHeaders.IF_MATCH, "\"0\""), acheteur,
                "{\"base\": \"CENT_GRAMMES\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        modifier(id, "\"1\"", "{\"code\": \"PRO-0001\", \"nom\": \"Poulet\", \"categorieId\": \"" + viandes + "\"}")
                .andExpect(status().isNoContent());
    }

    @Test
    void doitRefuserUnCodeDejaUtilise() throws Exception {
        // Arrange
        poulet();

        // Act
        ResultActions reponse = creer("pro-0001");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("catalogue.denree.code-deja-utilise"));
    }

    @Test
    void doitRendreIntrouvableLaDenreeDUnAutreTenant() throws Exception {
        // Arrange
        String id = poulet();

        // Act
        ResultActions reponse = envoyer(get(DENREES + "/" + id), Jetons.porteur(UUID.randomUUID(), "catalogue.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("catalogue.denree.introuvable"));
    }

    @Test
    void doitRefuserLEcritureALaSeuleLecture() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(DENREES), Jetons.porteur(locataire, "catalogue.lire"), "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaLectureSansPermission() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(DENREES), Jetons.porteur(locataire, "menu.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String poulet() throws Exception {
        return idCree(creer("PRO-0001"));
    }

    private ResultActions creer(String code) throws Exception {
        return envoyer(post(DENREES), acheteur, "{\"code\": \"" + code + "\", \"nom\": \"Poitrine de poulet\", \"categorieId\": \"" + viandes
                + "\", \"unitePrincipaleId\": \"" + kg + "\"}");
    }

    private ResultActions modifier(String id, String version, String corps) throws Exception {
        return envoyer(put(DENREES + "/" + id).header(HttpHeaders.IF_MATCH, version), acheteur, corps);
    }

    private ResultActions article(String denree, String version) throws Exception {
        return envoyer(post(DENREES + "/" + denree + "/articles").header(HttpHeaders.IF_MATCH, version), acheteur,
                "{\"fournisseurId\": \"" + fournisseur + "\", \"codeProduit\": \"DN-44120\", \"format\": \"Caisse de 4 × 4,5 kg\", "
                        + "\"uniteCommandeId\": \"" + caisse + "\", \"facteur\": 18}");
    }

    private String designer(String role, String code, String valeur) throws Exception {
        String catalogue = catalogue(code);
        String id = valeur(catalogue, valeur);
        designer(role, catalogue);
        return id;
    }

    private void designer(String role, String catalogue) throws Exception {
        envoyer(post("/api/v1/referentiels/designations"), acheteur, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
    }

    private String catalogue(String code) throws Exception {
        return idCree(envoyer(post(CATALOGUES), acheteur, "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}"));
    }

    private String valeur(String catalogue, String code) throws Exception {
        return idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), acheteur, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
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
