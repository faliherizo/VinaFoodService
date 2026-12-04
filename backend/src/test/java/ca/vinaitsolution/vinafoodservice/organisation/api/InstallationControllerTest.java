package ca.vinaitsolution.vinafoodservice.organisation.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sites, lieux de stockage et paramètres de bout en bout sur PostgreSQL réel (VF-01a, CA-2 à CA-6). */
class InstallationControllerTest extends IntegrationPostgres {

    private static final String INSTALLATIONS = "/api/v1/installations";
    private static final String CAMP = "{\"code\": \"CAMP-NORD\", \"nom\": \"Camp du lac Nord\", \"activeDu\": \"2020-01-01\"}";
    private static final String FROID = "{\"code\": \"FROID\", \"nom\": \"Chambre froide\"}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "organisation.lire", "organisation.administrer");

    @Test
    void doitListerActifUnSiteCreeAuFuseauDeLaPlateforme() throws Exception {
        // Arrange
        String id = idCree(creer(CAMP, administrateur));

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].code").value("CAMP-NORD"))
                .andExpect(jsonPath("$[0].nom").value("Camp du lac Nord"))
                .andExpect(jsonPath("$[0].activeDu").value("2020-01-01"))
                .andExpect(jsonPath("$[0].estActive").value(true))
                .andExpect(jsonPath("$[0].fuseau").value("America/Toronto"))
                .andExpect(jsonPath("$[0].regionId").doesNotExist())
                .andExpect(jsonPath("$[0].capacite").doesNotExist());
    }

    @Test
    void doitIndiquerLEmplacementDuSiteCree() throws Exception {
        // Act
        ResultActions reponse = creer(CAMP, administrateur);

        // Assert
        reponse.andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION,
                        "/api/v1/installations/" + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(),
                                "$.id")));
    }

    @Test
    void doitRefuserUnCodeDejaUtiliseDansLeTenant() throws Exception {
        // Arrange
        creer(CAMP, administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = creer(CAMP, administrateur);

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("organisation.installation.code-deja-utilise"));
    }

    @Test
    void doitPermettreLeMemeCodeDansUnAutreTenant() throws Exception {
        // Arrange
        creer(CAMP, administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = creer(CAMP, Jetons.porteur(UUID.randomUUID(), "organisation.administrer"));

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitRapporterLesChampsInvalides() throws Exception {
        // Act
        ResultActions reponse = creer("{\"code\": \"camp\", \"nom\": \"Camp\"}", administrateur);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("code"));
    }

    @Test
    void doitListerLeLieuDeStockageOuvertDansLeSite() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));
        String lieu = idCree(creerLieu(installation, FROID, administrateur));

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/" + installation + "/lieux-stockage")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(lieu))
                .andExpect(jsonPath("$[0].installationId").value(installation))
                .andExpect(jsonPath("$[0].code").value("FROID"))
                .andExpect(jsonPath("$[0].typeId").doesNotExist());
    }

    @Test
    void doitRefuserUnLieuDeStockageEnDoubleDansLeSite() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));
        creerLieu(installation, FROID, administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = creerLieu(installation, FROID, administrateur);

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("organisation.lieu-stockage.code-deja-utilise"));
    }

    @Test
    void doitRefuserUnLieuDeStockageDansUnSiteFerme() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));
        fermer(installation, "{\"date\": \"2026-01-01\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = creerLieu(installation, FROID, administrateur);

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("organisation.installation.fermee"));
    }

    @Test
    void doitAfficherInactifUnSiteFerme() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));
        fermer(installation, "{\"date\": \"2026-01-01\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(jsonPath("$[0].estActive").value(false))
                .andExpect(jsonPath("$[0].activeAu").value("2026-01-01"));
    }

    @Test
    void doitExigerUneDateDeFermeture() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));

        // Act
        ResultActions reponse = fermer(installation, "{}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("date"))
                .andExpect(jsonPath("$.erreurs[0].code").value("organisation.installation.date-requise"));
    }

    @Test
    void doitRefuserUneFermetureAnterieureALOuverture() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));

        // Act
        ResultActions reponse = fermer(installation, "{\"date\": \"2019-12-31\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("organisation.installation.fermeture-invalide"));
    }

    @Test
    void doitIsolerLesLieuxDUnSiteDUnAutreTenant() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));
        String voisin = Jetons.porteur(UUID.randomUUID(), "organisation.lire", "organisation.administrer");

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/" + installation + "/lieux-stockage")
                .header(HttpHeaders.AUTHORIZATION, voisin));

        // Assert
        reponse.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("organisation.installation.introuvable"));
    }

    @Test
    void doitIsolerLOuvertureDUnLieuDansUnSiteDUnAutreTenant() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));
        String voisin = Jetons.porteur(UUID.randomUUID(), "organisation.administrer");

        // Act
        ResultActions reponse = creerLieu(installation, FROID, voisin);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitIsolerLaFermetureDUnSiteDUnAutreTenant() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));

        // Act
        ResultActions reponse = mvc.perform(post(INSTALLATIONS + "/" + installation + "/fermeture")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "organisation.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"date\": \"2027-01-01\"}"));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitNeListerAucunSiteDUnAutreTenant() throws Exception {
        // Arrange
        creer(CAMP, administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "organisation.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitProposerLesCataloguesDuTenantSansDesignationInitiale() throws Exception {
        // Arrange
        String catalogue = catalogue(Jetons.porteur(locataire, "referentiel.administrer"), "natures-de-site");

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/parametres")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.catalogueTypesInstallationId").doesNotExist())
                .andExpect(jsonPath("$.catalogues[0].id").value(catalogue))
                .andExpect(jsonPath("$.catalogues[0].code").value("natures-de-site"))
                .andExpect(jsonPath("$.catalogues[0].libelles.fr-CA").value("Natures de site"));
    }

    @Test
    void doitRelireLeCatalogueDesigne() throws Exception {
        // Arrange
        String catalogue = catalogue(Jetons.porteur(locataire, "referentiel.administrer"), "natures-de-site");
        designer("\"" + catalogue + "\"").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/parametres")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(jsonPath("$.catalogueTypesInstallationId").value(catalogue));
    }

    @Test
    void doitRefuserDeDesignerLeCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        String catalogue = catalogue(Jetons.porteur(UUID.randomUUID(), "referentiel.administrer"), "natures-de-site");

        // Act
        ResultActions reponse = designer("\"" + catalogue + "\"");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("catalogueTypesInstallationId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("organisation.parametres.catalogue-inconnu"));
    }

    @Test
    void doitNeProposerAucunTypeApresRetraitDeLaDesignation() throws Exception {
        // Arrange
        typeInstallation("CAMP");
        designer("null").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/types").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitRefuserLaDesignationSansPermissionDAdministrer() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post(INSTALLATIONS + "/parametres")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.lire"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitNeProposerAucunTypeSansCatalogueDesigne() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/types").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitProposerLesTypesDuCatalogueDuTenant() throws Exception {
        // Arrange
        String type = typeInstallation("CAMP");

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/types").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(type))
                .andExpect(jsonPath("$[0].code").value("CAMP"))
                .andExpect(jsonPath("$[0].libelles.fr-CA").value("Libellé CAMP"))
                .andExpect(jsonPath("$[0].estEnVigueur").value(true));
    }

    @Test
    void doitListerLeTypeDUnSiteClasse() throws Exception {
        // Arrange
        String type = typeInstallation("CAMP");
        creer("{\"code\": \"CAMP-NORD\", \"nom\": \"Camp du lac Nord\", \"typeId\": \"" + type + "\"}",
                administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(jsonPath("$[0].typeId").value(type));
    }

    @Test
    void doitRefuserUnTypeDeSiteInconnu() throws Exception {
        // Act
        ResultActions reponse = creer("{\"code\": \"CAMP-NORD\", \"nom\": \"Camp du lac Nord\", \"typeId\": \""
                + UUID.randomUUID() + "\"}", administrateur);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("typeId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("organisation.installation.type-inconnu"));
    }

    @Test
    void doitRefuserLaCreationSansPermissionDAdministrer() throws Exception {
        // Act
        ResultActions reponse = creer(CAMP, Jetons.porteur(locataire, "organisation.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaLectureSansPermission() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitImplanterLeSiteDansSaRegionAvecSonFuseauEtSaCapacite() throws Exception {
        // Arrange
        String region = idCree(mvc.perform(post("/api/v1/regions").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"NORD\", \"nom\": \"Région Nord\"}")));
        creer("{\"code\": \"CAMP-NORD\", \"nom\": \"Camp du lac Nord\", \"regionId\": \"" + region
                + "\", \"fuseau\": \"America/Edmonton\", \"capacite\": 240}", administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(jsonPath("$[0].regionId").value(region))
                .andExpect(jsonPath("$[0].fuseau").value("America/Edmonton"))
                .andExpect(jsonPath("$[0].capacite").value(240));
    }

    @Test
    void doitRefuserParChampLaRegionDUnAutreTenantUnFuseauEtUneCapaciteInvalides() throws Exception {
        // Arrange
        String voisin = Jetons.porteur(UUID.randomUUID(), "organisation.administrer");
        String region = idCree(mvc.perform(post("/api/v1/regions").header(HttpHeaders.AUTHORIZATION, voisin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"NORD\", \"nom\": \"Région Nord\"}")));

        // Act
        ResultActions reponse = creer("{\"code\": \"CAMP-NORD\", \"nom\": \"Camp du lac Nord\", \"regionId\": \"" + region
                + "\", \"fuseau\": \"UTC\", \"capacite\": 0}", administrateur);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("fuseau", "capacite", "regionId")));
    }

    @Test
    void doitRefuserUneCapaciteFractionnaireSansLaTronquer() throws Exception {
        // Act
        ResultActions reponse = creer("{\"code\": \"CAMP-NORD\", \"nom\": \"Camp du lac Nord\", \"capacite\": 2.5}", administrateur);

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitTyperLeLieuDeStockageAvecLeCatalogueDesigne() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));
        String referentiel = Jetons.porteur(locataire, "referentiel.administrer");
        String rangements = catalogue(referentiel, "rangements");
        designer("null", "\"" + rangements + "\"").andExpect(status().isNoContent());
        String refrigere = valeur(referentiel, rangements, "REFRIGERE");
        creerLieu(installation, "{\"code\": \"FROID\", \"nom\": \"Chambre froide\", \"typeId\": \"" + refrigere + "\"}",
                administrateur).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/" + installation + "/lieux-stockage")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(jsonPath("$[0].typeId").value(refrigere));
    }

    @Test
    void doitProposerLesTypesDeLieuDuCatalogueDesigne() throws Exception {
        // Arrange
        String referentiel = Jetons.porteur(locataire, "referentiel.administrer");
        String rangements = catalogue(referentiel, "rangements");
        designer("null", "\"" + rangements + "\"").andExpect(status().isNoContent());
        String sec = valeur(referentiel, rangements, "SEC");

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/types-lieux").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(sec));
    }

    @Test
    void doitRefuserUnTypeDeLieuHorsDuCatalogueDesigne() throws Exception {
        // Arrange
        String installation = idCree(creer(CAMP, administrateur));

        // Act
        ResultActions reponse = creerLieu(installation, "{\"code\": \"FROID\", \"nom\": \"Chambre froide\", \"typeId\": \""
                + UUID.randomUUID() + "\"}", administrateur);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("typeId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("organisation.lieu-stockage.type-inconnu"));
    }

    @Test
    void doitRelireLesDeuxCataloguesDesignes() throws Exception {
        // Arrange
        String referentiel = Jetons.porteur(locataire, "referentiel.administrer");
        String sites = catalogue(referentiel, "natures-de-site");
        String rangements = catalogue(referentiel, "rangements");
        designer("\"" + sites + "\"", "\"" + rangements + "\"").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get(INSTALLATIONS + "/parametres").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(jsonPath("$.catalogueTypesInstallationId").value(sites))
                .andExpect(jsonPath("$.catalogueTypesLieuxId").value(rangements));
    }

    /**
     * Prépare un catalogue de nom quelconque (aucun nom n'est attendu par le logiciel), une valeur, et le désigne comme
     * catalogue des types de site du tenant.
     */
    private String typeInstallation(String code) throws Exception {
        String referentiel = Jetons.porteur(locataire, "referentiel.administrer");
        String catalogue = catalogue(referentiel, "natures-de-site");
        designer("\"" + catalogue + "\"").andExpect(status().isNoContent());
        return idCree(mvc.perform(post("/api/v1/referentiels/catalogues/" + catalogue + "/valeurs")
                .header(HttpHeaders.AUTHORIZATION, referentiel).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"Libellé " + code + "\"}, "
                        + "\"effetDu\": \"2020-01-01\"}")));
    }

    private String valeur(String jeton, String catalogue, String code) throws Exception {
        return idCree(mvc.perform(post("/api/v1/referentiels/catalogues/" + catalogue + "/valeurs")
                .header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"Libellé " + code + "\"}, "
                        + "\"effetDu\": \"2020-01-01\"}")));
    }

    private String catalogue(String jeton, String code) throws Exception {
        return idCree(mvc.perform(post("/api/v1/referentiels/catalogues")
                .header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"Natures de site\"}}")));
    }

    private ResultActions designer(String catalogue) throws Exception {
        return designer(catalogue, "null");
    }

    private ResultActions designer(String typesSite, String typesLieux) throws Exception {
        return mvc.perform(post(INSTALLATIONS + "/parametres").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"catalogueTypesInstallationId\": " + typesSite
                        + ", \"catalogueTypesLieuxId\": " + typesLieux + "}"));
    }

    private ResultActions creer(String corps, String jeton) throws Exception {
        return mvc.perform(post(INSTALLATIONS).header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions creerLieu(String installation, String corps, String jeton) throws Exception {
        return mvc.perform(post(INSTALLATIONS + "/" + installation + "/lieux-stockage").header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions fermer(String installation, String corps) throws Exception {
        return mvc.perform(post(INSTALLATIONS + "/" + installation + "/fermeture")
                .header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id");
    }
}
