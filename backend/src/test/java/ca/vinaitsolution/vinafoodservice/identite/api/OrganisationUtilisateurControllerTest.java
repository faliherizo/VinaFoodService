package ca.vinaitsolution.vinafoodservice.identite.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VF-01c de bout en bout sur PostgreSQL réel : rattachement d'un utilisateur à une organisation partenaire et portée qui en
 * découle. La cheffe détient, sur tout le tenant, la lecture et l'administration de la structure et des accès.
 */
class OrganisationUtilisateurControllerTest extends IntegrationPostgres {

    private static final String ACCES = "/api/v1/acces";
    private static final String PARTENAIRES = "/api/v1/organisations-partenaires";
    private static final String CHEFFE = "cheffe";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer",
            "organisation.lire", "organisation.administrer");

    @Autowired
    private Horloge horloge;

    private String cheffe;
    private String camp;
    private String cafeteria;
    private String boreale;

    @BeforeEach
    void preparer() throws Exception {
        cheffe = idCree(envoyer(post(ACCES + "/utilisateurs"), "{\"sujet\": \"" + CHEFFE + "\", \"nomAffiche\": \"Cheffe boréale\"}"));
        String role = idCree(envoyer(post(ACCES + "/roles"), "{\"code\": \"chef-cuisine\", \"nom\": \"Chef de cuisine\", "
                + "\"permissions\": [\"organisation.lire\", \"organisation.administrer\", \"identite.lire\", \"identite.administrer\"]}"));
        idCree(envoyer(post(ACCES + "/utilisateurs/" + cheffe + "/attributions"), "{\"roleId\": \"" + role + "\"}"));
        camp = site("CAMP");
        cafeteria = site("CAF");
        boreale = partenaire("BOREALE", "PRESTATAIRE");
    }

    @Test
    void doitLireLOrganisationDeLUtilisateurRattache() throws Exception {
        // Arrange
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.partenaireId").value(boreale));
    }

    @Test
    void doitLireUneOrganisationNullePourUnUtilisateurDuDonneurDOrdre() throws Exception {
        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.partenaireId").value(nullValue()));
    }

    @Test
    void doitLaisserTousLesSitesAUnUtilisateurDuDonneurDOrdre() throws Exception {
        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[*].id", containsInAnyOrder(camp, cafeteria)));
    }

    @Test
    void doitLimiterLaLectureDUnUtilisateurDuPrestataireAuxSitesQuIlDessertAujourdhui() throws Exception {
        // Arrange
        affecter(boreale, camp);
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains(camp)));
    }

    @Test
    void doitRefuserUneActionSurUnSiteQueLePrestataireNeDessertPas() throws Exception {
        // Arrange
        affecter(boreale, camp);
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = parLaCheffe(post("/api/v1/installations/" + cafeteria + "/lieux-stockage"),
                "{\"code\": \"FROID\", \"nom\": \"Chambre froide\"}");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitPermettreUneActionSurLeSiteDesservi() throws Exception {
        // Arrange
        affecter(boreale, camp);
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = parLaCheffe(post("/api/v1/installations/" + camp + "/lieux-stockage"),
                "{\"code\": \"FROID\", \"nom\": \"Chambre froide\"}");

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitInterdireAUnUtilisateurRattacheDeSeDetacherLuiMeme() throws Exception {
        // Arrange
        affecter(boreale, camp);
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, jetonDeLaCheffe()));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRetirerLeSiteDesLeJourDeFinDeLAffectation() throws Exception {
        // Arrange
        String affectation = affecter(boreale, camp);
        rattacher(cheffe, boreale);
        envoyer(post(PARTENAIRES + "/" + boreale + "/affectations/" + affectation + "/fin"),
                "{\"date\": \"" + horloge.aujourdhui() + "\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitNeDonnerAucunSiteAUnUtilisateurDUnFournisseur() throws Exception {
        // Arrange
        rattacher(cheffe, partenaire("DIST", "FOURNISSEUR"));

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitDetacherLUtilisateur() throws Exception {
        // Arrange
        rattacher(cheffe, boreale);

        // Act
        ResultActions retrait = mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        retrait.andExpect(status().isNoContent());
    }

    @Test
    void doitRendreSaPorteeAUnUtilisateurDetache() throws Exception {
        // Arrange
        rattacher(cheffe, boreale);
        mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(jsonPath("$[*].id", containsInAnyOrder(camp, cafeteria)));
    }

    @Test
    void doitExigerUnPartenaire() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(organisation(cheffe)), "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("partenaireId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("identite.organisation.requise"));
    }

    @Test
    void doitRefuserUnPartenaireInconnu() throws Exception {
        // Act
        ResultActions reponse = rattachement(cheffe, UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("identite.organisation.introuvable"));
    }

    @Test
    void doitRefuserUnPartenaireDUnAutreTenant() throws Exception {
        // Arrange
        String partenaireVoisin = idCree(mvc.perform(post(PARTENAIRES).header(HttpHeaders.AUTHORIZATION,
                        Jetons.porteur(UUID.randomUUID(), "organisation.lire", "organisation.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\": \"V\", \"nom\": \"Voisin\", \"nature\": \"PRESTATAIRE\"}")));

        // Act
        ResultActions reponse = rattachement(cheffe, partenaireVoisin);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendre404PourLOrganisationDUnUtilisateurInconnu() throws Exception {
        // Act
        ResultActions reponse = lire(organisation(UUID.randomUUID().toString()));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("identite.utilisateur.introuvable"));
    }

    @Test
    void doitRendre404PourRattacherUnUtilisateurInconnu() throws Exception {
        // Act
        ResultActions reponse = rattachement(UUID.randomUUID().toString(), boreale);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendre404PourLireDepuisUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, autreTenant()));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendre404PourDetacherDepuisUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, autreTenant()));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitExigerLAdministrationDesAccesPourRattacher() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(put(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteur(locataire, "identite.lire")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"partenaireId\": \"" + boreale + "\"}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitExigerLAdministrationDesAccesPourDetacher() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteur(locataire, "identite.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitExigerLaLectureDesAccesPourLire() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteur(locataire, "organisation.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitConsignerRattachementEtDetachementAuJournal() throws Exception {
        // Arrange
        rattacher(cheffe, boreale);
        mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isNoContent());

        // Act
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND objet = ? AND domaine IN ('identite.appartenance.definir', 'identite.appartenance.retirer')")
                .param(locataire).param(cheffe).query(Long.class).single();

        // Assert
        assertThat(consignees).isEqualTo(2L);
    }

    private String site(String code) throws Exception {
        return idCree(envoyer(post("/api/v1/installations"), "{\"code\": \"" + code + "\", \"nom\": \"Site " + code
                + "\", \"activeDu\": \"2020-01-01\"}"));
    }

    private String partenaire(String code, String nature) throws Exception {
        return idCree(envoyer(post(PARTENAIRES), "{\"code\": \"" + code + "\", \"nom\": \"Partenaire " + code + "\", \"nature\": \""
                + nature + "\"}"));
    }

    private String affecter(String partenaire, String site) throws Exception {
        return idCree(envoyer(post(PARTENAIRES + "/" + partenaire + "/affectations"), "{\"installationId\": \"" + site
                + "\", \"debut\": \"" + horloge.aujourdhui().minusDays(30) + "\"}"));
    }

    private void rattacher(String utilisateur, String partenaire) throws Exception {
        rattachement(utilisateur, partenaire).andExpect(status().isNoContent());
    }

    private ResultActions rattachement(String utilisateur, String partenaire) throws Exception {
        return envoyer(put(organisation(utilisateur)), "{\"partenaireId\": \"" + partenaire + "\"}");
    }

    private ResultActions installationsDeLaCheffe() throws Exception {
        return mvc.perform(get("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, jetonDeLaCheffe()));
    }

    private ResultActions parLaCheffe(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jetonDeLaCheffe()).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private String jetonDeLaCheffe() {
        return Jetons.porteurSujet(locataire, CHEFFE);
    }

    private static String autreTenant() {
        return Jetons.porteur(UUID.randomUUID(), "identite.lire", "identite.administrer");
    }

    private static String organisation(String utilisateur) {
        return ACCES + "/utilisateurs/" + utilisateur + "/organisation";
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, administrateur));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
