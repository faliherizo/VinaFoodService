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

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** MT-01 de bout en bout sur PostgreSQL réel : console plateforme et contrôle du tenant actif (CA-1 à CA-7). */
class LocataireControllerTest extends IntegrationPostgres {

    private static final String LOCATAIRES = "/api/v1/plateforme/locataires";
    private static final String MOTIF = "{\"motif\": \"Contrat résilié par l'établissement\"}";
    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.lire",
            "plateforme.locataires.administrer");

    @Test
    void doitInscrireUnTenantActifEtLeLire() throws Exception {
        // Arrange
        String code = LocataireFabrique.codeUnique();
        String id = idCree(inscrire(code));

        // Act
        ResultActions reponse = mvc.perform(get(LOCATAIRES + "/" + id).header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.nom").value("CISSS de l'Outaouais"))
                .andExpect(jsonPath("$.languesActives[1]").value("en-CA"))
                .andExpect(jsonPath("$.fuseauHoraire").value("America/Toronto"))
                .andExpect(jsonPath("$.administrateurInitial").value("admin@cisss"))
                .andExpect(jsonPath("$.statut").value("ACTIF"))
                .andExpect(jsonPath("$.motifSuspension").doesNotExist());
    }

    @Test
    void doitIndiquerLEmplacementDuTenantInscrit() throws Exception {
        // Act
        ResultActions reponse = inscrire(LocataireFabrique.codeUnique());

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                LOCATAIRES + "/" + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitServirLesUtilisateursDuTenantInscrit() throws Exception {
        // Arrange
        String id = idCree(inscrire(LocataireFabrique.codeUnique()));

        // Act
        ResultActions reponse = installations(id);

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitListerLesTenantsParPage() throws Exception {
        // Arrange
        idCree(inscrire(LocataireFabrique.codeUnique()));

        // Act
        ResultActions reponse = mvc.perform(get(LOCATAIRES + "?taille=1").header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements", hasSize(1)))
                .andExpect(jsonPath("$.total").value(greaterThanOrEqualTo(1)));
    }

    @Test
    void doitRefuserUnCodeDejaInscrit() throws Exception {
        // Arrange
        String code = LocataireFabrique.codeUnique();
        idCree(inscrire(code));

        // Act
        ResultActions reponse = inscrire(code);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("locataire.code-deja-utilise"));
    }

    @Test
    void doitRapporterChaqueChampInvalide() throws Exception {
        // Act
        ResultActions reponse = envoyer(LOCATAIRES, "{\"code\": \"X\", \"nom\": \"\", \"languesActives\": [\"en-CA\"], "
                + "\"fuseauHoraire\": \"Lune/Base\", \"administrateurInitial\": \"\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(5)))
                .andExpect(jsonPath("$.erreurs[2].champ").value("languesActives"))
                .andExpect(jsonPath("$.erreurs[3].code").value("locataire.fuseau-invalide"));
    }

    @Test
    void doitRefuserLesUtilisateursDUnTenantSuspendu() throws Exception {
        // Arrange
        String id = idCree(inscrire(LocataireFabrique.codeUnique()));
        envoyer(LOCATAIRES + "/" + id + "/suspension", MOTIF).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installations(id);

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitServirDeNouveauUnTenantReactive() throws Exception {
        // Arrange
        String id = idCree(inscrire(LocataireFabrique.codeUnique()));
        envoyer(LOCATAIRES + "/" + id + "/suspension", MOTIF).andExpect(status().isNoContent());
        envoyer(LOCATAIRES + "/" + id + "/reactivation", "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = installations(id);

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitAfficherLeMotifDUnTenantSuspendu() throws Exception {
        // Arrange
        String id = idCree(inscrire(LocataireFabrique.codeUnique()));
        envoyer(LOCATAIRES + "/" + id + "/suspension", MOTIF);

        // Act
        ResultActions reponse = mvc.perform(get(LOCATAIRES + "/" + id).header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("SUSPENDU"))
                .andExpect(jsonPath("$.motifSuspension").value("Contrat résilié par l'établissement"));
    }

    @Test
    void doitRefuserDeSuspendreDeuxFois() throws Exception {
        // Arrange
        String id = idCree(inscrire(LocataireFabrique.codeUnique()));
        envoyer(LOCATAIRES + "/" + id + "/suspension", MOTIF);

        // Act
        ResultActions reponse = envoyer(LOCATAIRES + "/" + id + "/suspension", MOTIF);

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("locataire.deja-suspendu"));
    }

    @Test
    void doitRepondre404PourUnTenantInconnu() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(LOCATAIRES + "/" + UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("locataire.introuvable"));
    }

    @Test
    void doitRefuserUnTenantNonInscrit() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/installations")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteurNonInscrit(UUID.randomUUID(), "organisation.lire")));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitRefuserLaConsoleAUnJetonDeTenantMemeMuniDeLaPermission() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(LOCATAIRES).header(HttpHeaders.AUTHORIZATION,
                Jetons.porteur(UUID.randomUUID(), "plateforme.locataires.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLesDonneesCliniquesAUnJetonDePlateforme() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/installations")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteurPlateforme("organisation.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLInscriptionSansPermissionDAdministrer() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post(LOCATAIRES)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteurPlateforme("plateforme.locataires.lire"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions inscrire(String code) throws Exception {
        return envoyer(LOCATAIRES, "{\"code\": \"" + code + "\", \"nom\": \"CISSS de l'Outaouais\", "
                + "\"languesActives\": [\"fr-CA\", \"en-CA\"], \"fuseauHoraire\": \"America/Toronto\", "
                + "\"administrateurInitial\": \"admin@cisss\"}");
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, operateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions installations(String locataire) throws Exception {
        return mvc.perform(get("/api/v1/installations").header(HttpHeaders.AUTHORIZATION,
                Jetons.porteurNonInscrit(UUID.fromString(locataire), "organisation.lire")));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id");
    }
}
