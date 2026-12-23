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

import java.time.LocalDate;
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
 * VF-01c et VF-85 de bout en bout sur PostgreSQL réel : rattachement positif d'un utilisateur au donneur d'ordre ou à une
 * organisation partenaire, daté par le serveur, et portée qui en découle (ADR 0101, 0201). La cheffe détient, par son rôle, la lecture
 * et l'administration de la structure et des accès ; sans appartenance en vigueur, elle n'a aucun accès.
 */
class OrganisationUtilisateurControllerTest extends IntegrationPostgres {

    private static final String ACCES = "/api/v1/acces";
    private static final String PARTENAIRES = "/api/v1/organisations-partenaires";
    private static final String CHEFFE = "cheffe";
    private static final String DONNEUR_ORDRE = "{\"donneurOrdre\": true}";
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
    void doitLireAucunRattachementPourUnUtilisateurNeuf() throws Exception {
        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.rattachement").value("AUCUN"))
                .andExpect(jsonPath("$.partenaireId").value(nullValue())).andExpect(jsonPath("$.periodes", hasSize(0)));
    }

    @Test
    void doitRefuserToutAccesAUnUtilisateurSansAppartenance() throws Exception {
        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRattacherPositivementAuDonneurDOrdreDepuisLeJourDuServeur() throws Exception {
        // Arrange
        rattacherAuDonneurDOrdre(cheffe);

        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.rattachement").value("DONNEUR_ORDRE"))
                .andExpect(jsonPath("$.depuis").value(horloge.aujourdhui().toString()))
                .andExpect(jsonPath("$.periodes", hasSize(1))).andExpect(jsonPath("$.periodes[0].fin").value(nullValue()));
    }

    @Test
    void doitLaisserTousLesSitesAUnUtilisateurRattacheAuDonneurDOrdre() throws Exception {
        // Arrange
        rattacherAuDonneurDOrdre(cheffe);

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[*].id", containsInAnyOrder(camp, cafeteria)));
    }

    @Test
    void doitLireLOrganisationDeLUtilisateurRattache() throws Exception {
        // Arrange
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.rattachement").value("ORGANISATION_PARTENAIRE"))
                .andExpect(jsonPath("$.partenaireId").value(boreale));
    }

    @Test
    void doitCorrigerLeRattachementOuvertLeJourMeme() throws Exception {
        // Arrange
        rattacherAuDonneurDOrdre(cheffe);
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(jsonPath("$.periodes", hasSize(1))).andExpect(jsonPath("$.periodes[0].partenaireId").value(boreale));
    }

    @Test
    void doitClorePeriodePrecedenteEtEnOuvrirUneAuChangementDOrganisation() throws Exception {
        // Arrange
        periode(cheffe, null, aujourdhui().minusDays(30), null);
        rattacher(cheffe, boreale);

        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(jsonPath("$.rattachement").value("ORGANISATION_PARTENAIRE"))
                .andExpect(jsonPath("$.periodes[*].rattachement", contains("ORGANISATION_PARTENAIRE", "DONNEUR_ORDRE")))
                .andExpect(jsonPath("$.periodes[1].fin").value(aujourdhui().toString()));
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
    void doitRefuserToutAccesAuPrestataireAvantLeDebutDeSaPeriode() throws Exception {
        // Arrange
        affecter(boreale, camp);
        periode(cheffe, boreale, aujourdhui().plusDays(10), null);

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitLimiterLePrestataireAuxSitesDesservisPendantSaPeriode() throws Exception {
        // Arrange
        affecter(boreale, camp);
        periode(cheffe, boreale, aujourdhui().minusDays(10), aujourdhui().plusDays(10));

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains(camp)));
    }

    @Test
    void doitRefuserToutAccesAuPrestataireApresLaFinDeSaPeriode() throws Exception {
        // Arrange
        affecter(boreale, camp);
        periode(cheffe, boreale, aujourdhui().minusDays(30), aujourdhui());

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isForbidden());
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
    void doitMettreFinAuRattachement() throws Exception {
        // Arrange
        rattacher(cheffe, boreale);

        // Act
        ResultActions retrait = mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        retrait.andExpect(status().isNoContent());
    }

    @Test
    void doitRetirerToutAccesALaFinDuRattachementSansLeRendreAuDonneurDOrdre() throws Exception {
        // Arrange
        rattacher(cheffe, boreale);
        mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installationsDeLaCheffe();

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitGarderLaPeriodeTermineeALHistorique() throws Exception {
        // Arrange
        periode(cheffe, boreale, aujourdhui().minusDays(30), null);
        mvc.perform(delete(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(organisation(cheffe));

        // Assert
        reponse.andExpect(jsonPath("$.rattachement").value("AUCUN")).andExpect(jsonPath("$.periodes", hasSize(1)))
                .andExpect(jsonPath("$.periodes[0].fin").value(aujourdhui().toString()));
    }

    @Test
    void doitRefuserUneDemandeSansRattachement() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(organisation(cheffe)), "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("rattachement"))
                .andExpect(jsonPath("$.erreurs[0].code").value("identite.appartenance.rattachement-invalide"));
    }

    @Test
    void doitRefuserUneDemandeAuDonneurDOrdreEtAUnPartenaireALaFois() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(organisation(cheffe)), "{\"donneurOrdre\": true, \"partenaireId\": \"" + boreale + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("identite.appartenance.rattachement-invalide"));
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
    void doitRendre404PourRattacherAuDonneurDOrdreDepuisUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(put(organisation(cheffe)).header(HttpHeaders.AUTHORIZATION, autreTenant())
                .contentType(MediaType.APPLICATION_JSON).content(DONNEUR_ORDRE));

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
                .content(DONNEUR_ORDRE));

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

    private LocalDate aujourdhui() {
        return horloge.aujourdhui();
    }

    /** Période posée directement en base : les dates passées ou futures ne s'obtiennent pas par l'API, datée par le serveur. */
    private void periode(String utilisateur, String partenaire, LocalDate debut, LocalDate fin) {
        proprietaire().sql("INSERT INTO identite.appartenance_organisation (locataire_id, id, utilisateur_id, donneur_ordre, "
                        + "partenaire_id, debut, fin) VALUES (?, ?, ?, ?, ?, ?, ?)")
                .param(locataire).param(UUID.randomUUID()).param(UUID.fromString(utilisateur)).param(partenaire == null)
                .param(partenaire == null ? null : UUID.fromString(partenaire)).param(debut).param(fin).update();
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

    private void rattacherAuDonneurDOrdre(String utilisateur) throws Exception {
        envoyer(put(organisation(utilisateur)), DONNEUR_ORDRE).andExpect(status().isNoContent());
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
