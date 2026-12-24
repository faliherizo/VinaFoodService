package ca.vinaitsolution.vinafoodservice.recette.api;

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

/** Bottin de recettes de bout en bout sur PostgreSQL réel (VF-04, EF-01, EF-03 à EF-07) : contrat, versions, accès. */
class RecettesControllerTest extends IntegrationPostgres {

    private static final String RECETTES = "/api/v1/recette/recettes";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final UUID locataire = UUID.randomUUID();
    private final String chef = Jetons.porteur(locataire, "recette.lire", "recette.ecrire", "recette.proposer", "recette.approuver",
            "catalogue.lire", "catalogue.ecrire", "referentiel.lire", "referentiel.administrer");
    private String casserole;
    private String four;
    private String louche;
    private String kg;
    private String ml;
    private String laitAllergene;
    private String poulet;
    private String lait;
    private String categorie;

    @BeforeEach
    void preparerLesCataloguesEtLesDenrees() throws Exception {
        casserole = designer("recette.types-plat", "types-plat", "CASSEROLE");
        four = designer("recette.modes-cuisson", "modes-cuisson", "FOUR");
        louche = designer("recette.ustensiles", "ustensiles", "LOUCHE_6");
        String unites = catalogue("unites-mesure");
        kg = valeur(unites, "KG");
        String litre = valeur(unites, "L");
        ml = valeur(unites, "ML");
        designer("catalogue.unites", unites);
        laitAllergene = designer("catalogue.allergenes", "allergenes", "LAIT");
        categorie = designer("catalogue.categories", "categories", "PROTEINES");
        poulet = denree("PRO-0001", "Poitrine de poulet", categorie, kg);
        lait = denree("LAI-0002", "Lait 2 %", categorie, litre);
        envoyer(put("/api/v1/catalogue/denrees/" + lait).header(HttpHeaders.IF_MATCH, "\"0\""), chef, "{\"code\": \"LAI-0002\", "
                + "\"nom\": \"Lait 2 %\", \"categorieId\": \"" + categorie + "\", \"allergenes\": [{\"allergeneId\": \"" + laitAllergene
                + "\", \"presence\": \"CONTIENT\"}]}").andExpect(status().isNoContent());
        envoyer(put("/api/v1/catalogue/denrees/" + lait + "/conversions").header(HttpHeaders.IF_MATCH, "\"1\""), chef,
                "{\"conversions\": [{\"uniteId\": \"" + ml + "\", \"facteur\": 0.001}]}").andExpect(status().isNoContent());
    }

    @Test
    void doitCreerUneRecetteAvecUnPremierBrouillon() throws Exception {
        // Arrange
        String id = recette("Poulet à la crème");

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id), chef);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.nom").value("Poulet à la crème"))
                .andExpect(jsonPath("$.typePlatId").value(casserole))
                .andExpect(jsonPath("$.etat").value("BROUILLON"))
                .andExpect(jsonPath("$.versionActive").value(nullValue()))
                .andExpect(jsonPath("$.versionBrouillon").value(1))
                .andExpect(jsonPath("$.versions[0].etat").value("BROUILLON"));
    }

    @Test
    void doitRefuserUnSecondMetsDeMemeNomSansEgardALaCasseNiAuxEspaces() throws Exception {
        // Arrange
        recette("Poulet à la crème");

        // Act
        ResultActions reponse = creer("  POULET   à la Crème ");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("recette.mets.deja-existant"));
    }

    @Test
    void doitEnregistrerLeBrouillonActiverLaVersionEtLaMettreALEchelle() throws Exception {
        // Arrange
        String id = recette("Poulet à la crème");
        brouillon(id, "\"0\"", brouillonComplet()).andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        activer(id, "\"1\"").andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id + "/versions/1?portions=148"), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("ACTIVE"))
                .andExpect(jsonPath("$.rendement").value(85.5))
                .andExpect(jsonPath("$.echelle.portions").value(148))
                .andExpect(jsonPath("$.echelle.facteur").value(14.8))
                .andExpect(jsonPath("$.ingredients[0].quantiteAProduire").value(22.2))
                .andExpect(jsonPath("$.ingredients[1].quantiteAProduire").value(7400))
                .andExpect(jsonPath("$.ingredients[1].enUnitePrincipale.valeur").value(7.4))
                .andExpect(jsonPath("$.etapes", hasSize(2)))
                .andExpect(jsonPath("$.ustensiles[0].ustensileId").value(louche))
                .andExpect(jsonPath("$.modeCuissonId").value(four))
                .andExpect(jsonPath("$.allergenes[0].allergeneId").value(laitAllergene))
                .andExpect(jsonPath("$.allergenes[0].presence").value("CONTIENT"))
                .andExpect(jsonPath("$.allergenes[0].denrees", contains("Lait 2 %")));
    }

    @Test
    void doitEnregistrerUnGabaritEtProposerSesComposantes() throws Exception {
        // Arrange
        String id = recette("Sauté de protéines");
        String tofu = denree("PRO-0003", "Tofu ferme", categorie, kg);
        brouillon(id, "\"0\"", gabarit(tofu)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id + "/versions/1"), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.estGabarit").value(true))
                .andExpect(jsonPath("$.ingredients[0].denreeId").value(poulet))
                .andExpect(jsonPath("$.ingredients[0].categorieId").value(categorie))
                .andExpect(jsonPath("$.ingredients[0].composantes[*].denreeId", contains(poulet, tofu)))
                .andExpect(jsonPath("$.ingredients[0].composantes[*].estPrevue", contains(true, false)))
                .andExpect(jsonPath("$.ingredients[0].composantes[*].estRetenue", contains(true, false)))
                .andExpect(jsonPath("$.ingredients[0].composantes[1].nom").value("Tofu ferme"))
                .andExpect(jsonPath("$.ingredients[0].composantes[1].quantite").value(1.2))
                .andExpect(jsonPath("$.ingredients[1].composantes", hasSize(0)));
    }

    @Test
    void doitLireUneVarianteMiseALEchelleSansCreerDeRecette() throws Exception {
        // Arrange
        String id = recette("Sauté de protéines");
        String tofu = denree("PRO-0003", "Tofu ferme", categorie, kg);
        brouillon(id, "\"0\"", gabarit(tofu)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id + "/versions/1?portions=20&substitution=1:" + tofu), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredients[0].denreeId").value(tofu))
                .andExpect(jsonPath("$.ingredients[0].nom").value("Tofu ferme"))
                .andExpect(jsonPath("$.ingredients[0].quantiteAProduire").value(2.4))
                .andExpect(jsonPath("$.ingredients[0].composantes[*].estRetenue", contains(false, true)));
        envoyer(get(RECETTES + "/" + id), chef).andExpect(jsonPath("$.versions", hasSize(1)))
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
    }

    @Test
    void doitRefuserUneSubstitutionMalFormee() throws Exception {
        // Arrange
        String id = recette("Sauté de protéines");

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id + "/versions/1?substitution=premier:tofu"), chef);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("substitution"))
                .andExpect(jsonPath("$.erreurs[0].code").value("recette.substitution.invalide"));
    }

    @Test
    void doitRefuserUneDenreeQuiNEstPasUnChoixDeLaComposante() throws Exception {
        // Arrange
        String id = recette("Sauté de protéines");
        String tofu = denree("PRO-0003", "Tofu ferme", categorie, kg);
        brouillon(id, "\"0\"", gabarit(tofu)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id + "/versions/1?substitution=1:" + lait), chef);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("recette.substitution.non-prevue"));
    }

    @Test
    void doitNommerLeSubstitutFautifDuBrouillon() throws Exception {
        // Arrange
        String id = recette("Sauté de protéines");

        // Act
        ResultActions reponse = brouillon(id, "\"0\"", "{\"portionsBase\": 10, \"ingredients\": [{\"denreeId\": \"" + poulet
                + "\", \"quantite\": 1.5, \"uniteId\": \"" + kg + "\", \"substituts\": [{\"denreeId\": \"" + UUID.randomUUID()
                + "\", \"quantite\": 1, \"uniteId\": \"" + kg + "\"}]}]}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("recette.substitut.denree-inconnue")));
    }

    @Test
    void doitOuvrirUneVersionCopieeDeLActiveEtRemplacerLActiveALActivation() throws Exception {
        // Arrange
        String id = recette("Poulet à la crème");
        brouillon(id, "\"0\"", brouillonComplet()).andExpect(status().isNoContent());
        activer(id, "\"1\"").andExpect(status().isNoContent());

        // Act
        ResultActions ouverture = envoyer(post(RECETTES + "/" + id + "/versions").header(HttpHeaders.IF_MATCH, "\"2\""), chef);

        // Assert
        ouverture.andExpect(status().isCreated()).andExpect(jsonPath("$.numero").value(2))
                .andExpect(header().string(HttpHeaders.ETAG, "\"3\""));
        envoyer(get(RECETTES + "/" + id + "/versions/2"), chef).andExpect(jsonPath("$.ingredients", hasSize(2)));
        activer(id, "\"3\"").andExpect(status().isNoContent());
        envoyer(get(RECETTES + "/" + id), chef).andExpect(jsonPath("$.versionActive").value(2))
                .andExpect(jsonPath("$.versions[*].etat", contains("REMPLACEE", "ACTIVE")));
    }

    @Test
    void doitRefuserUnSecondBrouillon() throws Exception {
        // Arrange
        String id = recette("Crêpes");

        // Act
        ResultActions reponse = envoyer(post(RECETTES + "/" + id + "/versions").header(HttpHeaders.IF_MATCH, "\"0\""), chef);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("recette.brouillon.deja-ouvert"));
    }

    @Test
    void doitRefuserDActiverUnBrouillonSansIngredientNiEtape() throws Exception {
        // Arrange
        String id = recette("Crêpes");

        // Act
        ResultActions reponse = activer(id, "\"0\"");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("recette.version.incomplete"));
    }

    @Test
    void doitNommerChaqueChampFautifDuBrouillon() throws Exception {
        // Arrange
        String id = recette("Crêpes");

        // Act
        ResultActions reponse = brouillon(id, "\"0\"", "{\"portionsBase\": 0, \"pertePreparation\": 96, \"temperatureCuisson\": 400, "
                + "\"ingredients\": [{\"denreeId\": \"" + poulet + "\", \"quantite\": 1, \"uniteId\": \"" + ml + "\"}], "
                + "\"etapes\": [\"\"], \"ustensiles\": [{\"ustensileId\": \"" + UUID.randomUUID() + "\", \"nombre\": 1}]}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", hasItem("portionsBase")))
                .andExpect(jsonPath("$.erreurs[*].champ", hasItem("pertePreparation")))
                .andExpect(jsonPath("$.erreurs[*].champ", hasItem("temperatureCuisson")))
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("recette.ingredient.unite-sans-conversion")))
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("recette.ustensile.inconnu")));
    }

    @Test
    void doitExigerLaVersionLueEtRefuserUneVersionDepassee() throws Exception {
        // Arrange
        String id = recette("Crêpes");
        String fiche = "{\"nom\": \"Crêpes fines\", \"typePlatId\": \"" + casserole + "\"}";
        envoyer(put(RECETTES + "/" + id).header(HttpHeaders.IF_MATCH, "\"0\""), chef, fiche).andExpect(status().isNoContent());

        // Act
        ResultActions sansVersion = envoyer(put(RECETTES + "/" + id), chef, fiche);

        // Assert
        sansVersion.andExpect(status().isPreconditionRequired());
        envoyer(put(RECETTES + "/" + id).header(HttpHeaders.IF_MATCH, "\"0\""), chef, fiche).andExpect(status().isConflict());
        envoyer(get(RECETTES + "/" + id), chef).andExpect(jsonPath("$.nom").value("Crêpes fines"));
    }

    @Test
    void doitFiltrerLeBottinParEtatEtParAllergeneExclu() throws Exception {
        // Arrange
        String poulets = recette("Poulet à la crème");
        brouillon(poulets, "\"0\"", brouillonComplet()).andExpect(status().isNoContent());
        activer(poulets, "\"1\"").andExpect(status().isNoContent());
        recette("Crêpes");

        // Act
        ResultActions sansLait = envoyer(get(RECETTES + "?allergeneExcluId=" + laitAllergene), chef);

        // Assert
        sansLait.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].nom", contains("Crêpes")))
                .andExpect(jsonPath("$.elements[0].estGabarit").value(false));
        envoyer(get(RECETTES + "?etat=ACTIVE"), chef).andExpect(jsonPath("$.elements[*].nom", contains("Poulet à la crème")))
                .andExpect(jsonPath("$.elements[0].allergenes[0].presence").value("CONTIENT"));
        envoyer(get(RECETTES + "?recherche=CRÊPE"), chef).andExpect(jsonPath("$.total").value(1));
        envoyer(get(RECETTES + "?etat=INCONNU"), chef).andExpect(status().isBadRequest());
    }

    @Test
    void doitRendreLesListesDeChoixEtProposerLesDenrees() throws Exception {
        // Act
        ResultActions references = envoyer(get("/api/v1/recette/references"), chef);

        // Assert
        references.andExpect(status().isOk()).andExpect(jsonPath("$.typesPlat[0].id").value(casserole))
                .andExpect(jsonPath("$.modesCuisson[0].code").value("FOUR"))
                .andExpect(jsonPath("$.unites[*].code", contains("KG", "L", "ML")))
                .andExpect(jsonPath("$.categories[0].id").value(categorie));
        envoyer(get("/api/v1/recette/denrees?recherche=lait"), chef).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(lait)).andExpect(jsonPath("$[0].unites", hasSize(2)));
        envoyer(get("/api/v1/recette/denrees?recherche=l"), chef).andExpect(status().isBadRequest());
    }

    @Test
    void doitRendreIntrouvableLaRecetteDUnAutreTenant() throws Exception {
        // Arrange
        String id = recette("Crêpes");

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id), Jetons.porteur(UUID.randomUUID(), "recette.lire"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("recette.recette.introuvable"));
    }

    @Test
    void doitRendreIntrouvableUneVersionInexistante() throws Exception {
        // Arrange
        String id = recette("Crêpes");

        // Act
        ResultActions reponse = envoyer(get(RECETTES + "/" + id + "/versions/7"), chef);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("recette.version.introuvable"));
    }

    @Test
    void doitReserverLActivationALaPermissionDApprobation() throws Exception {
        // Arrange
        String id = recette("Crêpes");
        String cuisinier = Jetons.porteur(locataire, "recette.lire", "recette.proposer");

        // Act
        ResultActions reponse = activer(id, "\"0\"", cuisinier);

        // Assert
        reponse.andExpect(status().isForbidden());
        envoyer(post(RECETTES), cuisinier, "{}").andExpect(status().isForbidden());
        envoyer(get(RECETTES), Jetons.porteur(locataire, "menu.lire")).andExpect(status().isForbidden());
    }

    private String recette(String nom) throws Exception {
        return JsonPath.read(creer(nom).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions creer(String nom) throws Exception {
        return envoyer(post(RECETTES), chef, "{\"nom\": \"" + nom + "\", \"typePlatId\": \"" + casserole + "\", \"portionsBase\": 10}");
    }

    private String brouillonComplet() {
        return "{\"portionsBase\": 10, \"portion\": {\"valeur\": 0.2, \"uniteId\": \"" + kg + "\"}, \"pertePreparation\": 5, "
                + "\"perteCuisson\": 10, \"modeCuissonId\": \"" + four + "\", \"tempsPreparation\": 20, \"tempsCuisson\": 35, "
                + "\"temperatureCuisson\": 180, \"consigneMaintien\": \"Garder à 60 °C ou plus\", \"temperatureMaintien\": 60, "
                + "\"dureeMaintien\": 120, \"ingredients\": [{\"denreeId\": \"" + poulet + "\", \"quantite\": 1.5, \"uniteId\": \"" + kg
                + "\", \"precision\": \"en cubes\"}, {\"denreeId\": \"" + lait + "\", \"quantite\": 500, \"uniteId\": \"" + ml + "\"}], "
                + "\"etapes\": [\"Saisir le poulet.\", \"Napper et cuire.\"], "
                + "\"ustensiles\": [{\"ustensileId\": \"" + louche + "\", \"nombre\": 1}]}";
    }

    /** Gabarit : 1,5 kg de poulet (ou 1,2 kg de tofu), 500 ml de lait, une étape. */
    private String gabarit(String tofu) {
        return "{\"portionsBase\": 10, \"ingredients\": [{\"denreeId\": \"" + poulet + "\", \"quantite\": 1.5, \"uniteId\": \"" + kg
                + "\", \"substituts\": [{\"denreeId\": \"" + tofu + "\", \"quantite\": 1.2, \"uniteId\": \"" + kg + "\"}]}, "
                + "{\"denreeId\": \"" + lait + "\", \"quantite\": 500, \"uniteId\": \"" + ml + "\"}], \"etapes\": [\"Saisir.\"]}";
    }

    private ResultActions brouillon(String id, String version, String corps) throws Exception {
        return envoyer(put(RECETTES + "/" + id + "/brouillon").header(HttpHeaders.IF_MATCH, version), chef, corps);
    }

    private ResultActions activer(String id, String version) throws Exception {
        return activer(id, version, chef);
    }

    private ResultActions activer(String id, String version, String jeton) throws Exception {
        return envoyer(post(RECETTES + "/" + id + "/brouillon/activation").header(HttpHeaders.IF_MATCH, version), jeton);
    }

    private String denree(String code, String nom, String categorie, String unite) throws Exception {
        return JsonPath.read(envoyer(post("/api/v1/catalogue/denrees"), chef, "{\"code\": \"" + code + "\", \"nom\": \"" + nom
                + "\", \"categorieId\": \"" + categorie + "\", \"unitePrincipaleId\": \"" + unite + "\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String designer(String role, String code, String valeur) throws Exception {
        String catalogue = catalogue(code);
        String id = valeur(catalogue, valeur);
        designer(role, catalogue);
        return id;
    }

    private void designer(String role, String catalogue) throws Exception {
        envoyer(post("/api/v1/referentiels/designations"), chef, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
    }

    private String catalogue(String code) throws Exception {
        return JsonPath.read(envoyer(post(CATALOGUES), chef, "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String valeur(String catalogue, String code) throws Exception {
        return JsonPath.read(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), chef, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
