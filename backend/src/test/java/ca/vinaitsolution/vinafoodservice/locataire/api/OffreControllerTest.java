package ca.vinaitsolution.vinafoodservice.locataire.api;

import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-10 b sur la chaîne de sécurité réelle : catalogue des offres (CA-1, CA-2), attribution qui borne les modules (CA-3), plafond de
 * licences à l'inscription d'un utilisateur (CA-4), abonnement lu (CA-5), refus d'un jeton de tenant (CA-6).
 */
class OffreControllerTest extends IntegrationPostgres {

    private static final String OFFRES = "/api/v1/plateforme/offres";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer",
            "notification.administrer");
    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer",
            "plateforme.offres.lire", "plateforme.offres.administrer");
    private final String code = LocataireFabrique.codeUnique();

    private ResultActions creer(String corps) throws Exception {
        return mvc.perform(post(OFFRES).header(HttpHeaders.AUTHORIZATION, operateur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private String creerOffre(int licences, int plafond) throws Exception {
        return creerOffre("\"modulesOptionnels\": [\"notification\"]", licences, plafond);
    }

    private String creerOffre(String modules, int licences, int plafond) throws Exception {
        String corps = creer("{\"code\": \"" + code + "\", \"nom\": \"Offre essentielle\", " + modules + ", \"licencesIncluses\": "
                + licences + ", \"plafondLicences\": " + plafond + "}").andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString();
        return JsonPath.read(corps, "$.id");
    }

    private ResultActions attribuer(String offre) throws Exception {
        return mvc.perform(post("/api/v1/plateforme/locataires/" + locataire + "/abonnement").header(HttpHeaders.AUTHORIZATION, operateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"offre\": \"" + offre + "\"}"));
    }

    @Test
    void doitCreerPuisListerUneOffre() throws Exception {
        // Arrange
        creerOffre(10, 20);

        // Act
        ResultActions reponse = mvc.perform(get(OFFRES).header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code == '" + code + "')].modulesOptionnels[0]").value("notification"))
                .andExpect(jsonPath("$[?(@.code == '" + code + "')].plafondLicences").value(20));
    }

    @Test
    void doitRefuserUneCompositionInvalideEtUnCodeDejaUtilise() throws Exception {
        // Arrange
        creerOffre(10, 20);

        // Act
        ResultActions reponse = creer("{\"code\": \"" + code + "\", \"nom\": \"Alertes\", \"modulesInclus\": [\"inconnu\", \"identite\"], "
                + "\"licencesIncluses\": 5}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("locataire.module-inconnu")))
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("locataire.module-socle")));
        creer("{\"code\": \"" + code + "\", \"nom\": \"Copie\", \"licencesIncluses\": 5}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("locataire.offre.code-deja-utilise"));
    }

    @Test
    void doitBornerLesModulesDuTenantParSonOffre() throws Exception {
        // Arrange
        attribuer(creerOffre("\"modulesInclus\": []", 10, 20)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/plateforme/locataires/" + locataire + "/modules")
                .header(HttpHeaders.AUTHORIZATION, operateur).contentType(MediaType.APPLICATION_JSON).content("{\"inactifs\": []}"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("locataire.module-hors-offre"));
        mvc.perform(get("/api/v1/configuration/session").header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(jsonPath("$.permissions", not(hasItem("notification.administrer"))))
                .andExpect(jsonPath("$.permissions", hasItem("identite.lire")));
    }

    @Test
    void doitRefuserDInscrireUnUtilisateurAuPlafondDeLOffre() throws Exception {
        // Arrange
        attribuer(creerOffre(1, 1)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/acces/utilisateurs").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"sujet\": \"mgagnon\", \"nomAffiche\": \"Marie Gagnon\"}"));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("identite.licences.plafond-atteint"));
    }

    @Test
    void doitRefuserUneOffreDontLePlafondEstDejaDepasse() throws Exception {
        // Act
        ResultActions reponse = attribuer(creerOffre(0, 0));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("locataire.offre.plafond-depasse"));
    }

    @Test
    void doitLireLAbonnementDuTenant() throws Exception {
        // Arrange
        attribuer(creerOffre(10, 20)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/plateforme/locataires/" + locataire + "/abonnement")
                .header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.offre.code").value(code)).andExpect(jsonPath("$.licencesActives").value(1));
    }

    @Test
    void doitModifierUneOffreMaisPlusSaCompositionUneFoisAttribuee() throws Exception {
        // Arrange
        String offre = creerOffre(10, 20);
        attribuer(offre).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = mvc.perform(post(OFFRES + "/" + offre).header(HttpHeaders.AUTHORIZATION, operateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nom\": \"Offre essentielle 2028\", \"modulesOptionnels\": [\"notification\"], "
                        + "\"licencesIncluses\": 12}"));

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(post(OFFRES + "/" + offre).header(HttpHeaders.AUTHORIZATION, operateur).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\": \"Réduite\", \"licencesIncluses\": 12}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("locataire.offre.en-usage"));
    }

    @Test
    void doitListerLesModulesDeLaPlateformeAvecLeSocleEtLesDependances() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/plateforme/modules").header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code == 'identite')].estSocle").value(true))
                .andExpect(jsonPath("$[?(@.code == 'notification')].estSocle").value(false));
    }

    @Test
    void doitRefuserLeCatalogueEtLAbonnementAUnJetonDeTenantEtUnTenantInconnu() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(OFFRES).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/plateforme/locataires/" + locataire + "/abonnement").header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/plateforme/locataires/" + UUID.randomUUID() + "/abonnement").header(HttpHeaders.AUTHORIZATION, operateur))
                .andExpect(status().isNotFound());
    }
}
