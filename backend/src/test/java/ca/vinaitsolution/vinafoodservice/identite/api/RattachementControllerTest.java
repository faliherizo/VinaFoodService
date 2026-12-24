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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-12 a de bout en bout : jeton RS256 d'un fournisseur d'essai, tenant déduit de l'émetteur, compte exigé (CA-1 à CA-4), rattachement
 * par l'administrateur ou par invitation (CA-8), PostgreSQL réel.
 */
class RattachementControllerTest extends IntegrationPostgres {

    private static final String ACCES = "/api/v1/acces";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer");
    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.administrer");
    private final FournisseurOidcEssai essai = new FournisseurOidcEssai();
    private final FournisseurOidcEssai voisin = new FournisseurOidcEssai();
    private String compte;

    @BeforeEach
    void inscrireLeFournisseurEtLeCompte() throws Exception {
        configurer(locataire, essai);
        compte = idCree(envoyer(administrateur, ACCES + "/utilisateurs", "{\"sujet\": \"jtremblay\", \"nomAffiche\": \"Jeanne Tremblay\"}"));
        String role = idCree(envoyer(administrateur, ACCES + "/roles", "{\"code\": \"lecteur\", \"nom\": \"Lecteur\", "
                + "\"permissions\": [\"organisation.lire\"]}"));
        idCree(envoyer(administrateur, ACCES + "/utilisateurs/" + compte + "/attributions", "{\"roleId\": \"" + role + "\"}"));
        mvc.perform(put(ACCES + "/utilisateurs/" + compte + "/organisation").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"donneurOrdre\": true}")).andExpect(status().isNoContent());
    }

    @AfterEach
    void arreter() {
        essai.close();
        voisin.close();
    }

    private void configurer(UUID tenant, FournisseurOidcEssai fournisseur) throws Exception {
        Jetons.inscrire(tenant);
        envoyer(operateur, "/api/v1/plateforme/locataires/" + tenant + "/fournisseur-identite", "{\"emetteur\": \""
                + fournisseur.emetteur() + "\", \"adresseCles\": \"" + fournisseur.adresseCles() + "\", \"clientId\": \"client\", "
                + "\"audience\": \"" + FournisseurOidcEssai.AUDIENCE + "\", \"etendue\": \"api://x/acces\", "
                + "\"revendicationSujet\": \"oid\", \"estActif\": true}").andExpect(status().isNoContent());
    }

    private String personne(String oid) {
        return "Bearer " + essai.signer(essai.personne(oid));
    }

    private ResultActions rattacher(String oid) throws Exception {
        return envoyer(administrateur, ACCES + "/utilisateurs/" + compte + "/identites", "{\"sujetExterne\": \"" + oid + "\"}");
    }

    private String inviter() throws Exception {
        return JsonPath.read(envoyer(administrateur, ACCES + "/utilisateurs/" + compte + "/invitation", "{}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.code");
    }

    @Test
    void doitServirLaPersonneRattachee() throws Exception {
        // Arrange
        idCree(rattacher("oid-jeanne"));

        // Act
        ResultActions reponse = lire(personne("oid-jeanne"), "/api/v1/installations");

        // Assert
        reponse.andExpect(status().isOk());
        lire(personne("oid-jeanne"), "/api/v1/connexion/compte").andExpect(jsonPath("$.estRattache").value(true));
    }

    @Test
    void doitRefuserUnePersonneSansCompteEtLeLuiDire() throws Exception {
        // Act
        ResultActions reponse = lire(personne("oid-inconnu"), "/api/v1/connexion/compte");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estRattache").value(false));
        lire(personne("oid-inconnu"), "/api/v1/installations").andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaPersonneDontLeCompteEstDesactive() throws Exception {
        // Arrange
        idCree(rattacher("oid-jeanne"));
        envoyer(administrateur, ACCES + "/utilisateurs/" + compte + "/desactivation", "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(personne("oid-jeanne"), "/api/v1/installations");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRattacherParInvitationUneSeuleFois() throws Exception {
        // Arrange
        String code = inviter();

        // Act
        ResultActions reponse = envoyer(personne("oid-jeanne"), "/api/v1/connexion/invitation", "{\"code\": \"" + code + "\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(personne("oid-jeanne"), "/api/v1/installations").andExpect(status().isOk());
        envoyer(personne("oid-autre"), "/api/v1/connexion/invitation", "{\"code\": \"" + code + "\"}")
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("identite.invitation.invalide"));
    }

    @Test
    void doitNeJamaisJournaliserLeCodeDInvitation() throws Exception {
        // Arrange
        String code = inviter();
        envoyer(personne("oid-jeanne"), "/api/v1/connexion/invitation", "{\"code\": \"" + code + "\"}").andExpect(status().isNoContent());

        // Act
        long divulgations = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration j WHERE j.locataire_id = ? "
                + "AND j::text LIKE ?").params(locataire, "%" + code + "%").query(Long.class).single();

        // Assert
        assertThat(divulgations).isZero();
    }

    @Test
    void doitRefuserUneInvitationSansIdentiteExterne() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, "/api/v1/connexion/invitation", "{\"code\": \"" + "A".repeat(43) + "\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("identite.externe.absente"));
    }

    @Test
    void doitListerPuisDetacherUneIdentite() throws Exception {
        // Arrange
        String identite = idCree(rattacher("oid-jeanne"));
        lire(administrateur, ACCES + "/utilisateurs/" + compte + "/identites").andExpect(jsonPath("$[0].id").value(identite))
                .andExpect(jsonPath("$[0].sujetExterne").value("oid-jeanne"));

        // Act
        ResultActions reponse = envoyer(administrateur, ACCES + "/utilisateurs/" + compte + "/identites/" + identite + "/retrait", "{}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(personne("oid-jeanne"), "/api/v1/installations").andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLeRepertoireDUnAutreTenant() throws Exception {
        // Arrange
        idCree(rattacher("oid-jeanne"));
        configurer(UUID.randomUUID(), voisin);
        String jetonVoisin = "Bearer " + voisin.signer(voisin.personne("oid-jeanne"));
        lire(jetonVoisin, "/api/v1/connexion/compte").andExpect(jsonPath("$.estRattache").value(false));

        // Act
        ResultActions reponse = lire(jetonVoisin, "/api/v1/installations");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserSansErreurQuandLeFournisseurEstEnPanne() throws Exception {
        // Arrange
        String jeton = personne("oid-jeanne");
        essai.close();

        // Act
        ResultActions reponse = lire(jeton, "/api/v1/installations");

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitReconnaitreLAdministrateurInitialDesigneParSonSujetExterne() throws Exception {
        // Act
        ResultActions reponse = lire(personne("administrateur-initial-test"), ACCES + "/roles");

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitIsolerLesIdentitesDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "identite.lire"), ACCES + "/utilisateurs/" + compte + "/identites");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
