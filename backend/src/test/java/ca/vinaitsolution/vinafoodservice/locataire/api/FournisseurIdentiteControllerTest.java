package ca.vinaitsolution.vinafoodservice.locataire.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fournisseur d'un tenant par la console de l'éditeur et lien direct d'une organisation, sur la chaîne de sécurité réelle (MT-12 a). */
class FournisseurIdentiteControllerTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();
    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer");
    private final String emetteur = "https://idp.exemple.ca/" + UUID.randomUUID();

    @BeforeEach
    void inscrire() {
        Jetons.inscrire(locataire);
    }

    private String chemin() {
        return "/api/v1/plateforme/locataires/" + locataire + "/fournisseur-identite";
    }

    private boolean visible;

    private ResultActions definir(String jeton, String emetteurSaisi) throws Exception {
        return mvc.perform(post(chemin()).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content("{\"emetteur\": \"" + emetteurSaisi + "\", \"adresseCles\": \"" + emetteurSaisi + "/cles\", \"clientId\": \"client\", "
                        + "\"audience\": \"api\", \"etendue\": \"api://x/acces\", \"revendicationSujet\": \"oid\", \"estActif\": true, \"estVisibleAuChoix\": " + visible + "}"));
    }

    private ResultActions lire(String adresse) throws Exception {
        return mvc.perform(get(adresse).header(HttpHeaders.AUTHORIZATION, operateur));
    }

    private String code() {
        return "t-" + locataire.toString().replace("-", "");
    }

    @Test
    void doitDefinirPuisRelireLeFournisseur() throws Exception {
        // Act
        ResultActions reponse = definir(operateur, emetteur);

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(chemin()).andExpect(jsonPath("$.fournisseur.emetteur").value(emetteur)).andExpect(jsonPath("$.fournisseur.estActif").value(true))
                .andExpect(jsonPath("$.fournisseur.revendicationSujet").value("oid"));
    }

    @Test
    void doitRendreUnTenantSansFournisseur() throws Exception {
        // Act
        ResultActions reponse = lire(chemin());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.fournisseur").doesNotExist());
    }

    @Test
    void doitRefuserUneAdresseInvalide() throws Exception {
        // Act
        ResultActions reponse = definir(operateur, "ftp://idp.exemple.ca");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("emetteur"));
    }

    @Test
    void doitRefuserUnJetonDeTenant() throws Exception {
        // Act
        ResultActions reponse = definir(Jetons.porteur(locataire, "identite.administrer"), emetteur);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRendreLOrganisationParSonCodeSansSession() throws Exception {
        // Arrange
        definir(operateur, emetteur);

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/connexion/organisations/" + code()));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.nom").value("Tenant de test"))
                .andExpect(jsonPath("$.emetteur").value(emetteur)).andExpect(jsonPath("$.audience").doesNotExist());
    }

    @Test
    void doitProposerDansLaListeLaSeuleOrganisationRendueVisible() throws Exception {
        // Arrange
        definir(operateur, emetteur).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/connexion/organisations")).andExpect(jsonPath("$[?(@.code == '" + code() + "')]").isEmpty());
        visible = true;
        definir(operateur, emetteur).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/connexion/organisations"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code == '" + code() + "')].nom").value(hasItem("Tenant de test")))
                .andExpect(jsonPath("$[0].emetteur").doesNotExist());
        lire(chemin()).andExpect(jsonPath("$.fournisseur.estVisibleAuChoix").value(true));
    }

    @Test
    void doitRepondreDeMemePourUneOrganisationSansFournisseurOuInconnue() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/connexion/organisations/" + code()));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("locataire.organisation-introuvable"));
        mvc.perform(get("/api/v1/connexion/organisations/inconnue")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("locataire.organisation-introuvable"));
    }

    @Test
    void doitTaireUneOrganisationSuspendue() throws Exception {
        // Arrange
        definir(operateur, emetteur);
        mvc.perform(post("/api/v1/plateforme/locataires/" + locataire + "/suspension").header(HttpHeaders.AUTHORIZATION, operateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"motif\": \"Contrat échu\"}")).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/connexion/organisations/" + code()));

        // Assert
        reponse.andExpect(status().isNotFound());
    }
}
