package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** MT-07 de bout en bout sur PostgreSQL réel (Spring Data JPA / Hibernate) : critères CA-1 à CA-6 et CA-T de la fiche. */
class AccesControllerTest extends IntegrationPostgres {

    private static final String ACCES = "/api/v1/acces";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer",
            "organisation.lire", "organisation.administrer");

    @Test
    void doitCreerUnRoleEtLeLister() throws Exception {
        // Arrange
        String role = idCree(role("gestionnaire-site", "\"referentiel.lire\", \"organisation.lire\""));

        // Act
        ResultActions reponse = lire(ACCES + "/roles");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'gestionnaire-site')].id").value(hasItem(role)))
                .andExpect(jsonPath("$[?(@.code == 'gestionnaire-site')].nom").value(hasItem("Rôle gestionnaire-site")))
                .andExpect(jsonPath("$[?(@.code == 'gestionnaire-site')].permissions[0]").value(hasItem("organisation.lire")))
                .andExpect(jsonPath("$[?(@.code == 'gestionnaire-site')].permissions[1]").value(hasItem("referentiel.lire")));
    }

    @Test
    void doitIndiquerLEmplacementDuRoleCree() throws Exception {
        // Act
        ResultActions reponse = role("gestionnaire-site", "\"referentiel.lire\"");

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                ACCES + "/roles/" + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitListerLesPermissionsAttribuablesSansCellesDeLaPlateforme() throws Exception {
        // Act
        ResultActions reponse = lire(ACCES + "/permissions");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItems("notification.administrer", "identite.administrer",
                        "organisation.lire", "referentiel.administrer")))
                .andExpect(jsonPath("$", not(hasItem("plateforme.locataires.lire"))));
    }

    @Test
    void doitRefuserUnePermissionInconnue() throws Exception {
        // Act
        ResultActions reponse = role("gestionnaire-site", "\"recette.tout\"");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("permissions"))
                .andExpect(jsonPath("$.erreurs[0].code").value("identite.role.permission-inconnue"));
    }

    @Test
    void doitRefuserUnePermissionDeLaPlateforme() throws Exception {
        // Act
        ResultActions reponse = role("operateur", "\"plateforme.locataires.administrer\"");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("identite.role.permissions-invalides"));
    }

    @Test
    void doitRefuserUnCodeDeRoleDejaUtilise() throws Exception {
        // Arrange
        idCree(role("gestionnaire-site", "\"referentiel.lire\""));

        // Act
        ResultActions reponse = role("gestionnaire-site", "\"referentiel.lire\"");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("identite.role.code-deja-utilise"));
    }

    @Test
    void doitInscrireEtListerUnUtilisateur() throws Exception {
        // Arrange
        String id = idCree(utilisateur("jtremblay"));

        // Act
        ResultActions reponse = lire(ACCES + "/utilisateurs?taille=5");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[?(@.sujet == 'jtremblay')].id").value(hasItem(id)))
                .andExpect(jsonPath("$.elements[?(@.sujet == 'jtremblay')].nomAffiche").value(hasItem("Jeanne Tremblay")))
                .andExpect(jsonPath("$.elements[?(@.sujet == 'jtremblay')].estActif").value(hasItem(true)));
    }

    @Test
    void doitRefuserUnSujetDejaInscrit() throws Exception {
        // Arrange
        idCree(utilisateur("jtremblay"));

        // Act
        ResultActions reponse = utilisateur("jtremblay");

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("identite.utilisateur.sujet-deja-inscrit"));
    }

    @Test
    void doitRefuserUneRouteQueLeRoleNePermetPas() throws Exception {
        // Arrange
        attribuer(inscrit("jtremblay"), idCree(role("gestionnaire-site", "\"referentiel.lire\"")), null);

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, Jetons.porteurSujet(locataire,
                "jtremblay")).contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"CAMP-NORD\", \"nom\": \"Camp Nord\"}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitAccorderLesPermissionsDuRoleAttribue() throws Exception {
        // Arrange
        attribuer(inscrit("jtremblay"), idCree(role("lecteur", "\"organisation.lire\"")), null);

        // Act
        ResultActions reponse = installationsPar(Jetons.porteurSujet(locataire, "jtremblay"));

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitRefuserLaRequeteSuivanteApresRevocation() throws Exception {
        // Arrange
        String utilisateur = inscrit("jtremblay");
        String attribution = idCree(attribuer(utilisateur, idCree(role("lecteur", "\"organisation.lire\"")), null));
        envoyer(ACCES + "/utilisateurs/" + utilisateur + "/attributions/" + attribution + "/retrait", "{}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installationsPar(Jetons.porteurSujet(locataire, "jtremblay"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaRequeteSuivanteDUnUtilisateurDesactive() throws Exception {
        // Arrange
        String utilisateur = inscrit("jtremblay");
        attribuer(utilisateur, idCree(role("lecteur", "\"organisation.lire\"")), null);
        envoyer(ACCES + "/utilisateurs/" + utilisateur + "/desactivation", "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installationsPar(Jetons.porteurSujet(locataire, "jtremblay"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitServirDeNouveauUnUtilisateurReactive() throws Exception {
        // Arrange
        String utilisateur = inscrit("jtremblay");
        attribuer(utilisateur, idCree(role("lecteur", "\"organisation.lire\"")), null);
        envoyer(ACCES + "/utilisateurs/" + utilisateur + "/desactivation", "{}");
        envoyer(ACCES + "/utilisateurs/" + utilisateur + "/reactivation", "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installationsPar(Jetons.porteurSujet(locataire, "jtremblay"));

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitRefuserDeDesactiverDeuxFois() throws Exception {
        // Arrange
        String utilisateur = idCree(utilisateur("jtremblay"));
        envoyer(ACCES + "/utilisateurs/" + utilisateur + "/desactivation", "{}");

        // Act
        ResultActions reponse = envoyer(ACCES + "/utilisateurs/" + utilisateur + "/desactivation", "{}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("identite.utilisateur.deja-desactive"));
    }

    @Test
    void doitDonnerALAdministrateurInitialLesSeulsAccesDAdministration() throws Exception {
        // Arrange
        String initial = Jetons.porteurSujet(locataire, "administrateur-initial-test");
        mvc.perform(get(ACCES + "/roles").header(HttpHeaders.AUTHORIZATION, initial)).andExpect(status().isOk());

        // Act
        ResultActions reponse = installationsPar(initial);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitPermettreALAdministrateurInitialSeulDeSAttribuerUnRole() throws Exception {
        // Arrange
        String initial = Jetons.porteurSujet(UUID.randomUUID(), "administrateur-initial-test");
        String role = idCree(par(initial, ACCES + "/roles", "{\"code\": \"lecteur\", \"nom\": \"Lecteur\", "
                + "\"permissions\": [\"organisation.lire\"]}"));
        String lui = idCree(par(initial, ACCES + "/utilisateurs", "{\"sujet\": \"administrateur-initial-test\", "
                + "\"nomAffiche\": \"Administrateur initial\"}"));
        idCree(par(initial, ACCES + "/utilisateurs/" + lui + "/attributions", "{\"roleId\": \"" + role + "\"}"));
        rattacherAuDonneurDOrdre(initial, lui);

        // Act
        ResultActions reponse = installationsPar(initial);

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitRefuserLesPermissionsDuRoleTantQueLeCompteInscritNEstPasRattache() throws Exception {
        // Arrange
        String initial = Jetons.porteurSujet(UUID.randomUUID(), "administrateur-initial-test");
        String role = idCree(par(initial, ACCES + "/roles", "{\"code\": \"lecteur\", \"nom\": \"Lecteur\", "
                + "\"permissions\": [\"organisation.lire\"]}"));
        String lui = idCree(par(initial, ACCES + "/utilisateurs", "{\"sujet\": \"administrateur-initial-test\", "
                + "\"nomAffiche\": \"Administrateur initial\"}"));
        idCree(par(initial, ACCES + "/utilisateurs/" + lui + "/attributions", "{\"roleId\": \"" + role + "\"}"));

        // Act
        ResultActions reponse = installationsPar(initial);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserALAdministrateurInitialDeSAttribuerUnRoleQuandIlNEstPlusSeul() throws Exception {
        // Arrange
        String initial = Jetons.porteurSujet(locataire, "administrateur-initial-test");
        String role = idCree(role("lecteur", "\"organisation.lire\""));
        String lui = idCree(utilisateur("administrateur-initial-test"));
        String collegue = idCree(utilisateur("collegue"));

        // Act
        ResultActions reponse = par(initial, ACCES + "/utilisateurs/" + lui + "/attributions", "{\"roleId\": \"" + role + "\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("identite.attribution.auto-attribution"));
        idCree(par(initial, ACCES + "/utilisateurs/" + collegue + "/attributions", "{\"roleId\": \"" + role + "\"}"));
    }

    @Test
    void doitLimiterLesInstallationsALaPorteeAttribuee() throws Exception {
        // Arrange
        String hull = idCree(installation("HULL"));
        idCree(installation("HGAT"));

        // Act
        ResultActions reponse = installationsPar(Jetons.porteurLimite(locataire, UUID.fromString(hull), "organisation.lire"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("HULL"));
    }

    @Test
    void doitMasquerLesUnitesDUneInstallationHorsPortee() throws Exception {
        // Arrange
        String hull = idCree(installation("HULL"));
        String gatineau = idCree(installation("HGAT"));

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/installations/" + gatineau + "/lieux-stockage").header(
                HttpHeaders.AUTHORIZATION, Jetons.porteurLimite(locataire, UUID.fromString(hull), "organisation.lire")));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserUneAttributionSurUneInstallationInconnue() throws Exception {
        // Arrange
        String utilisateur = idCree(utilisateur("jtremblay"));
        String role = idCree(role("lecteur", "\"organisation.lire\""));

        // Act
        ResultActions reponse = attribuer(utilisateur, role, UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("identite.attribution.installation-inconnue"));
    }

    @Test
    void doitListerLesAttributionsDUnUtilisateur() throws Exception {
        // Arrange
        String hull = idCree(installation("HULL"));
        String utilisateur = idCree(utilisateur("jtremblay"));
        String attribution = idCree(attribuer(utilisateur, idCree(role("lecteur", "\"organisation.lire\"")), hull));

        // Act
        ResultActions reponse = lire(ACCES + "/utilisateurs/" + utilisateur + "/attributions");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(attribution))
                .andExpect(jsonPath("$[0].codeRole").value("lecteur"))
                .andExpect(jsonPath("$[0].installationId").value(hull));
    }

    @Test
    void doitRefuserUneAttributionEnDouble() throws Exception {
        // Arrange
        String utilisateur = idCree(utilisateur("jtremblay"));
        String role = idCree(role("lecteur", "\"organisation.lire\""));
        idCree(attribuer(utilisateur, role, null));

        // Act
        ResultActions reponse = attribuer(utilisateur, role, null);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("identite.attribution.deja-existante"));
    }

    @Test
    void doitExigerLeRoleDeLAttribution() throws Exception {
        // Arrange
        String utilisateur = idCree(utilisateur("jtremblay"));

        // Act
        ResultActions reponse = envoyer(ACCES + "/utilisateurs/" + utilisateur + "/attributions", "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("identite.attribution.role-requis"));
    }

    @Test
    void doitRefuserLeRoleDUnAutreTenant() throws Exception {
        // Arrange
        String etranger = idCree(par(Jetons.porteur(UUID.randomUUID(), "identite.administrer"), ACCES + "/roles",
                "{\"code\": \"lecteur\", \"nom\": \"Lecteur\", \"permissions\": [\"organisation.lire\"]}"));
        String utilisateur = idCree(utilisateur("jtremblay"));

        // Act
        ResultActions reponse = attribuer(utilisateur, etranger, null);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("identite.attribution.role-inconnu"));
    }

    @Test
    void doitIsolerLesAttributionsDUnUtilisateurDUnAutreTenant() throws Exception {
        // Arrange
        String utilisateur = idCree(utilisateur("jtremblay"));

        // Act
        ResultActions reponse = mvc.perform(get(ACCES + "/utilisateurs/" + utilisateur + "/attributions")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "identite.lire")));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserDeRetirerUneAttributionInconnue() throws Exception {
        // Arrange
        String utilisateur = idCree(utilisateur("jtremblay"));

        // Act
        ResultActions reponse = envoyer(ACCES + "/utilisateurs/" + utilisateur + "/attributions/" + UUID.randomUUID()
                + "/retrait", "{}");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserLaCreationDeRoleSansPermissionDAdministrer() throws Exception {
        // Act
        ResultActions reponse = par(Jetons.porteur(locataire, "identite.lire"), ACCES + "/roles", "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions role(String code, String permissions) throws Exception {
        return envoyer(ACCES + "/roles", "{\"code\": \"" + code + "\", \"nom\": \"Rôle " + code + "\", \"permissions\": ["
                + permissions + "]}");
    }

    private ResultActions utilisateur(String sujet) throws Exception {
        return envoyer(ACCES + "/utilisateurs", "{\"sujet\": \"" + sujet + "\", \"nomAffiche\": \"Jeanne Tremblay\"}");
    }

    /** Compte inscrit et rattaché au donneur d'ordre (ADR 0201) : sans rattachement, ses rôles n'ouvrent rien. */
    private String inscrit(String sujet) throws Exception {
        String id = idCree(utilisateur(sujet));
        rattacherAuDonneurDOrdre(administrateur, id);
        return id;
    }

    private void rattacherAuDonneurDOrdre(String jeton, String utilisateur) throws Exception {
        mvc.perform(put(ACCES + "/utilisateurs/" + utilisateur + "/organisation").header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{\"donneurOrdre\": true}")).andExpect(status().isNoContent());
    }

    private ResultActions attribuer(String utilisateur, String role, String installation) throws Exception {
        String portee = installation == null ? "" : ", \"installationId\": \"" + installation + "\"";
        return envoyer(ACCES + "/utilisateurs/" + utilisateur + "/attributions", "{\"roleId\": \"" + role + "\"" + portee
                + "}");
    }

    private ResultActions installation(String code) throws Exception {
        return envoyer("/api/v1/installations", "{\"code\": \"" + code + "\", \"nom\": \"Installation " + code + "\", "
                + "\"activeDu\": \"2020-01-01\"}");
    }

    private ResultActions installationsPar(String jeton) throws Exception {
        return mvc.perform(get("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return par(administrateur, chemin, corps);
    }

    private ResultActions par(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, administrateur));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id");
    }
}
