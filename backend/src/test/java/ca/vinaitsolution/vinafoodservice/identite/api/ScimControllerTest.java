package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.support.FournisseurOidcEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Provisionnement SCIM 2.0 de bout en bout (ENF-08, ENF-09, ADR 0111) : jeton SCIM du tenant, comptes rattachés au fournisseur
 * fédéré, groupes liés à des rôles, effet sur la session de la personne dès la requête suivante ; PostgreSQL réel.
 */
class ScimControllerTest extends IntegrationPostgres {

    private static final String SCIM_JSON = "application/scim+json";
    private static final String UTILISATEURS = "/scim/v2/Users";
    private static final String GROUPES = "/scim/v2/Groups";
    private static final String PATCH_OP = "{\"schemas\": [\"urn:ietf:params:scim:api:messages:2.0:PatchOp\"], \"Operations\": [%s]}";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer");
    private final FournisseurOidcEssai essai = new FournisseurOidcEssai();
    private String scim;
    private String role;

    @BeforeEach
    void preparerLeTenant() throws Exception {
        envoyer(Jetons.porteurPlateforme("plateforme.locataires.administrer"), post("/api/v1/plateforme/locataires/" + locataire
                + "/fournisseur-identite"), "{\"emetteur\": \"" + essai.emetteur() + "\", \"adresseCles\": \"" + essai.adresseCles()
                + "\", \"clientId\": \"client\", \"audience\": \"" + FournisseurOidcEssai.AUDIENCE + "\", \"etendue\": \"api://x/acces\", "
                + "\"revendicationSujet\": \"oid\", \"estActif\": true}").andExpect(status().isNoContent());
        scim = "Bearer " + JsonPath.read(envoyer(administrateur, post("/api/v1/acces/scim/jeton"), "")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.jeton");
        role = JsonPath.read(envoyer(administrateur, post("/api/v1/acces/roles"), "{\"code\": \"cuisinier\", \"nom\": \"Cuisinier\", "
                + "\"permissions\": [\"organisation.lire\"]}").andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(), "$.id");
    }

    @AfterEach
    void arreter() {
        essai.close();
    }

    private String personne(String oid) {
        return "Bearer " + essai.signer(essai.personne(oid));
    }

    private String utilisateur(String nom) throws Exception {
        return idCree(scim(post(UTILISATEURS), "{\"schemas\": [\"urn:ietf:params:scim:schemas:core:2.0:User\"], \"userName\": \"" + nom
                + "\", \"externalId\": \"oid-" + nom + "\", \"name\": {\"formatted\": \"Nom " + nom + "\"}, \"active\": true}"));
    }

    private String groupe(String nom, String... membres) throws Exception {
        String liste = String.join(", ", List.of(membres).stream().map(membre -> "{\"value\": \"" + membre + "\"}").toList());
        return idCree(scim(post(GROUPES), "{\"displayName\": \"" + nom + "\", \"members\": [" + liste + "]}"));
    }

    private void lier(String groupe) throws Exception {
        envoyer(administrateur, put("/api/v1/acces/groupes-provisionnes/" + groupe + "/roles"), "{\"roleIds\": [\"" + role + "\"]}")
                .andExpect(status().isNoContent());
    }

    @Test
    void doitCreerUnCompteRattacheAuFournisseurDuTenant() throws Exception {
        // Act
        ResultActions reponse = scim(post(UTILISATEURS), "{\"userName\": \"jtremblay@exemple.test\", \"externalId\": \"oid-jeanne\", "
                + "\"displayName\": \"Jeanne Tremblay\"}");

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(content().contentTypeCompatibleWith(SCIM_JSON))
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith(UTILISATEURS + "/")))
                .andExpect(jsonPath("$.userName").value("jtremblay@exemple.test")).andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.meta.resourceType").value("User"));
        lire(personne("oid-jeanne"), "/api/v1/connexion/compte").andExpect(jsonPath("$.estRattache").value(true));
        lire(personne("oid-jeanne"), "/api/v1/installations").andExpect(status().isForbidden());
    }

    @Test
    void doitJournaliserLeProvisionnementAuNomDuClientSCIM() throws Exception {
        // Arrange
        utilisateur("jtremblay");

        // Act
        List<String> acteurs = proprietaire().sql("SELECT acteur FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine = 'identite.compte-provisionne.creer'").params(locataire).query(String.class).list();

        // Assert
        assertThat(acteurs).containsExactly("scim");
    }

    @Test
    void doitLireUnCompteParSonIdentifiant() throws Exception {
        // Arrange
        String jeanne = utilisateur("jtremblay");

        // Act
        ResultActions reponse = scim(get(UTILISATEURS + "/" + jeanne), null);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(jeanne)).andExpect(jsonPath("$.externalId").value("oid-jtremblay"))
                .andExpect(jsonPath("$.displayName").value("Nom jtremblay"))
                .andExpect(jsonPath("$.meta.location").value(UTILISATEURS + "/" + jeanne));
        scim(get(UTILISATEURS).param("filter", " "), null).andExpect(jsonPath("$.totalResults").value(1));
    }

    @Test
    void doitCreerUnCompteInactifQuiNOuvreRien() throws Exception {
        // Act
        ResultActions reponse = scim(post(UTILISATEURS), "{\"userName\": \"inactif\", \"externalId\": \"oid-inactif\", \"active\": false}");

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.displayName").value("inactif"));
        lire(personne("oid-inactif"), "/api/v1/installations").andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserUnMembreIllisible() throws Exception {
        // Act
        ResultActions reponse = scim(post(GROUPES), "{\"displayName\": \"Cuisiniers\", \"members\": [{\"value\": \"pas-un-uuid\"}]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("identite.scim.membre-inconnu"));
    }

    @Test
    void doitDonnerLesRolesDuGroupeAuMembrePuisLesRetirer() throws Exception {
        // Arrange
        String jeanne = utilisateurRattache("jtremblay");
        String cuisiniers = groupe("Cuisiniers", jeanne);
        lier(cuisiniers);
        lire(personne("oid-jtremblay"), "/api/v1/installations").andExpect(status().isOk());

        // Act
        ResultActions reponse = scim(patch(GROUPES + "/" + cuisiniers), PATCH_OP.formatted("{\"op\": \"remove\", \"path\": "
                + "\"members[value eq \\\"" + jeanne + "\\\"]\"}"));

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(personne("oid-jtremblay"), "/api/v1/installations").andExpect(status().isForbidden());
        lire(administrateur, "/api/v1/acces/groupes-provisionnes").andExpect(jsonPath("$.elements[0].nombreMembres").value(0))
                .andExpect(jsonPath("$.elements[0].roleIds[0]").value(role));
    }

    @Test
    void doitAjouterRenommerEtViderUnGroupe() throws Exception {
        // Arrange
        String jeanne = utilisateur("jtremblay");
        String cuisiniers = groupe("Cuisiniers");
        scim(patch(GROUPES + "/" + cuisiniers), PATCH_OP.formatted("{\"op\": \"Add\", \"path\": \"members\", \"value\": [{\"value\": \""
                + jeanne + "\"}]}, {\"op\": \"Replace\", \"value\": {\"displayName\": \"Chefs\", \"externalId\": \"g-1\"}}"))
                .andExpect(status().isNoContent());
        scim(get(GROUPES + "/" + cuisiniers), null).andExpect(jsonPath("$.displayName").value("Chefs"))
                .andExpect(jsonPath("$.externalId").value("g-1")).andExpect(jsonPath("$.members[0].value").value(jeanne));

        // Act
        ResultActions reponse = scim(patch(GROUPES + "/" + cuisiniers), PATCH_OP.formatted("{\"op\": \"remove\", \"path\": \"members\"}, "
                + "{\"op\": \"remove\", \"path\": \"externalId\"}"));

        // Assert
        reponse.andExpect(status().isNoContent());
        scim(get(GROUPES + "/" + cuisiniers), null).andExpect(jsonPath("$.members").isEmpty())
                .andExpect(jsonPath("$.externalId").doesNotExist());
    }

    @Test
    void doitDesactiverEtRenommerUnCompteParPatch() throws Exception {
        // Arrange
        String jeanne = utilisateur("jtremblay");

        // Act
        ResultActions reponse = scim(patch(UTILISATEURS + "/" + jeanne), PATCH_OP.formatted("{\"op\": \"Replace\", \"path\": \"active\", "
                + "\"value\": \"False\"}, {\"op\": \"replace\", \"value\": {\"userName\": \"jeanne.t\", \"displayName\": \"Jeanne T.\"}}"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false)).andExpect(jsonPath("$.userName").value("jeanne.t"))
                .andExpect(jsonPath("$.displayName").value("Jeanne T."));
        lire(personne("oid-jtremblay"), "/api/v1/installations").andExpect(status().isForbidden());
    }

    @Test
    void doitFiltrerEtPaginerLesComptes() throws Exception {
        // Arrange
        utilisateur("jtremblay");
        utilisateur("pgagnon");

        // Act
        ResultActions reponse = scim(get(UTILISATEURS).param("filter", "userName eq \"JTremblay\""), null);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.totalResults").value(1))
                .andExpect(jsonPath("$.Resources[0].userName").value("jtremblay"))
                .andExpect(jsonPath("$.schemas[0]").value("urn:ietf:params:scim:api:messages:2.0:ListResponse"));
        scim(get(UTILISATEURS).param("startIndex", "2").param("count", "1"), null).andExpect(jsonPath("$.totalResults").value(2))
                .andExpect(jsonPath("$.startIndex").value(2)).andExpect(jsonPath("$.itemsPerPage").value(1));
        scim(get(UTILISATEURS).param("filter", "externalId eq \"oid-pgagnon\""), null).andExpect(jsonPath("$.totalResults").value(1));
    }

    @Test
    void doitFiltrerLesGroupesParNom() throws Exception {
        // Arrange
        groupe("Cuisiniers");
        groupe("Commis");

        // Act
        ResultActions reponse = scim(get(GROUPES).param("filter", "displayName eq \"commis\""), null);

        // Assert
        reponse.andExpect(jsonPath("$.totalResults").value(1)).andExpect(jsonPath("$.Resources[0].displayName").value("Commis"));
        scim(get(GROUPES), null).andExpect(jsonPath("$.totalResults").value(2));
    }

    @Test
    void doitRefuserUnFiltreNonPrisEnCharge() throws Exception {
        // Act
        ResultActions reponse = scim(get(UTILISATEURS).param("filter", "userName sw \"j\""), null);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.scimType").value("invalidFilter"))
                .andExpect(jsonPath("$.status").value("400")).andExpect(jsonPath("$.detail").value("identite.scim.filtre-invalide"));
        scim(get(UTILISATEURS).param("filter", "title eq \"x\""), null).andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserUnNomDUtilisateurDejaPris() throws Exception {
        // Arrange
        utilisateur("jtremblay");

        // Act
        ResultActions reponse = scim(post(UTILISATEURS), "{\"userName\": \"JTREMBLAY\", \"externalId\": \"oid-autre\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.scimType").value("uniqueness"));
    }

    @Test
    void doitRefuserUnCompteInvalideOuUnCorpsIllisible() throws Exception {
        // Act
        ResultActions reponse = scim(post(UTILISATEURS), "{\"userName\": \"deux mots\", \"externalId\": \"oid-x\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.scimType").value("invalidValue"));
        scim(post(UTILISATEURS), "{").andExpect(status().isBadRequest()).andExpect(jsonPath("$.scimType").value("invalidSyntax"));
        scim(patch(UTILISATEURS + "/" + utilisateur("jtremblay")), PATCH_OP.formatted("{\"op\": \"move\", \"path\": \"active\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserUnMembreInconnuEtUnGroupeTropGrand() throws Exception {
        // Act
        ResultActions reponse = scim(post(GROUPES), "{\"displayName\": \"Cuisiniers\", \"members\": [{\"value\": \"" + UUID.randomUUID()
                + "\"}]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("identite.scim.membre-inconnu"));
    }

    @Test
    void doitRetirerUnCompteQuiNEstPlusServi() throws Exception {
        // Arrange
        String jeanne = utilisateur("jtremblay");
        lier(groupe("Cuisiniers", jeanne));

        // Act
        ResultActions reponse = scim(delete(UTILISATEURS + "/" + jeanne), null);

        // Assert
        reponse.andExpect(status().isNoContent());
        scim(get(UTILISATEURS + "/" + jeanne), null).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value("404"));
        lire(personne("oid-jtremblay"), "/api/v1/installations").andExpect(status().isForbidden());
    }

    @Test
    void doitRetirerUnGroupeEtSesRoles() throws Exception {
        // Arrange
        String jeanne = utilisateur("jtremblay");
        String cuisiniers = groupe("Cuisiniers", jeanne);
        lier(cuisiniers);

        // Act
        ResultActions reponse = scim(delete(GROUPES + "/" + cuisiniers), null);

        // Assert
        reponse.andExpect(status().isNoContent());
        scim(get(GROUPES + "/" + cuisiniers), null).andExpect(status().isNotFound());
        lire(personne("oid-jtremblay"), "/api/v1/installations").andExpect(status().isForbidden());
    }

    @Test
    void doitRendre404PourUnIdentifiantMalFormeOuInconnu() throws Exception {
        // Act
        ResultActions reponse = scim(get(UTILISATEURS + "/pas-un-uuid"), null);

        // Assert
        reponse.andExpect(status().isNotFound());
        scim(delete(GROUPES + "/" + UUID.randomUUID()), null).andExpect(status().isNotFound());
        scim(patch(GROUPES + "/pas-un-uuid"), PATCH_OP.formatted("")).andExpect(status().isNotFound());
        scim(patch(UTILISATEURS + "/pas-un-uuid"), PATCH_OP.formatted("")).andExpect(status().isNotFound());
        scim(delete(UTILISATEURS + "/pas-un-uuid"), null).andExpect(status().isNotFound());
        scim(get(GROUPES + "/pas-un-uuid"), null).andExpect(status().isNotFound());
    }

    @Test
    void doitIsolerLesComptesDUnAutreTenant() throws Exception {
        // Arrange
        String jeanne = utilisateur("jtremblay");
        UUID voisin = UUID.randomUUID();
        String jetonVoisin = "Bearer " + JsonPath.read(envoyer(Jetons.porteur(voisin, "identite.lire", "identite.administrer"),
                post("/api/v1/acces/scim/jeton"), "").andReturn().getResponse().getContentAsString(), "$.jeton");

        // Act
        ResultActions reponse = mvc.perform(get(UTILISATEURS + "/" + jeanne).header(HttpHeaders.AUTHORIZATION, jetonVoisin));

        // Assert
        reponse.andExpect(status().isNotFound());
        mvc.perform(get(UTILISATEURS).header(HttpHeaders.AUTHORIZATION, jetonVoisin)).andExpect(jsonPath("$.totalResults").value(0));
    }

    @Test
    void doitRefuserQuUnMembreDuGroupeChangeLesRolesDeSonPropreGroupe() throws Exception {
        // Arrange
        String jeanne = utilisateurRattache("jtremblay");
        String administration = groupe("Administration", jeanne);
        String acces = JsonPath.read(envoyer(administrateur, post("/api/v1/acces/roles"), "{\"code\": \"acces\", \"nom\": \"Accès\", "
                + "\"permissions\": [\"identite.lire\", \"identite.administrer\"]}").andExpect(status().isCreated()).andReturn()
                .getResponse().getContentAsString(), "$.id");
        envoyer(administrateur, put("/api/v1/acces/groupes-provisionnes/" + administration + "/roles"), "{\"roleIds\": [\"" + acces
                + "\"]}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(personne("oid-jtremblay"), put("/api/v1/acces/groupes-provisionnes/" + administration + "/roles"),
                "{\"roleIds\": [\"" + acces + "\", \"" + role + "\"]}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("identite.attribution.auto-attribution"));
    }

    @Test
    void doitRefuserUnJetonAbsentFauxRevoqueOuDeSession() throws Exception {
        // Arrange
        envoyer(administrateur, delete("/api/v1/acces/scim/jeton"), "").andExpect(status().isNoContent());

        // Act
        ResultActions revoque = scim(get(UTILISATEURS), null);

        // Assert
        revoque.andExpect(status().isUnauthorized()).andExpect(content().contentTypeCompatibleWith(SCIM_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.schemas[0]").value("urn:ietf:params:scim:api:messages:2.0:Error"))
                .andExpect(jsonPath("$.status").value("401"));
        mvc.perform(get(UTILISATEURS)).andExpect(status().isUnauthorized());
        mvc.perform(get(UTILISATEURS).header(HttpHeaders.AUTHORIZATION, "Bearer " + locataire + "." + "x".repeat(43)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(UTILISATEURS).header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isUnauthorized());
    }

    @Test
    void doitRefuserLeJetonSCIMDUnTenantSuspendu() throws Exception {
        // Arrange
        envoyer(Jetons.porteurPlateforme("plateforme.locataires.administrer"), post("/api/v1/plateforme/locataires/" + locataire
                + "/suspension"), "{\"motif\": \"Contrat suspendu\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = scim(get(UTILISATEURS), null);

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitRefuserLeJetonSCIMSurLAPIDeLApplication() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/acces/roles").header(HttpHeaders.AUTHORIZATION, scim));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitDecrireLesCapacitesDuPointSCIM() throws Exception {
        // Act
        ResultActions reponse = scim(get("/scim/v2/ServiceProviderConfig"), null);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.patch.supported").value(true))
                .andExpect(jsonPath("$.bulk.supported").value(false)).andExpect(jsonPath("$.filter.supported").value(true));
    }

    @Test
    void doitRefuserUnCompteSansFournisseurActif() throws Exception {
        // Arrange
        UUID sansFournisseur = UUID.randomUUID();
        String jeton = "Bearer " + JsonPath.read(envoyer(Jetons.porteur(sansFournisseur, "identite.administrer"),
                post("/api/v1/acces/scim/jeton"), "").andReturn().getResponse().getContentAsString(), "$.jeton");

        // Act
        ResultActions reponse = mvc.perform(post(UTILISATEURS).header(HttpHeaders.AUTHORIZATION, jeton).contentType(SCIM_JSON)
                .content("{\"userName\": \"jtremblay\", \"externalId\": \"oid-j\"}"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.scimType").value("invalidValue"));
    }

    private ResultActions scim(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        MockHttpServletRequestBuilder avecJeton = requete.header(HttpHeaders.AUTHORIZATION, scim).accept(SCIM_JSON);
        return mvc.perform(corps == null ? avecJeton : avecJeton.contentType(SCIM_JSON).content(corps));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    /** Utilisateur provisionné, puis rattaché au donneur d'ordre par l'administrateur : SCIM ne rattache personne (ADR 0201). */
    private String utilisateurRattache(String nom) throws Exception {
        String id = utilisateur(nom);
        envoyer(administrateur, put("/api/v1/acces/utilisateurs/" + id + "/organisation"), "{\"donneurOrdre\": true}")
                .andExpect(status().isNoContent());
        return id;
    }

    private ResultActions envoyer(String jeton, MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
