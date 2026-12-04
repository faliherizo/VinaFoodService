package ca.vinaitsolution.vinafoodservice.organisation.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Organisations partenaires et affectations de bout en bout sur PostgreSQL réel (VF-01b, CA-1 à CA-7). */
class PartenaireControllerTest extends IntegrationPostgres {

    private static final String PARTENAIRES = "/api/v1/organisations-partenaires";
    private static final String BOREALE = "{\"code\": \"BOREALE\", \"nom\": \"Cuisine boréale\", \"nature\": \"PRESTATAIRE\"}";
    private static final String DIST = "{\"code\": \"DIST\", \"nom\": \"Distribution Nord\", \"nature\": \"FOURNISSEUR\", "
            + "\"numeroExterne\": \"F-0042\"}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "organisation.lire", "organisation.administrer");

    @Test
    void doitListerLesPartenairesParCode() throws Exception {
        // Arrange
        String boreale = idCree(post(PARTENAIRES, BOREALE));
        String dist = idCree(post(PARTENAIRES, DIST));

        // Act
        ResultActions reponse = mvc.perform(get(PARTENAIRES).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(contains(boreale, dist)))
                .andExpect(jsonPath("$[1].nature").value("FOURNISSEUR")).andExpect(jsonPath("$[1].numeroExterne").value("F-0042"))
                .andExpect(jsonPath("$[0].numeroExterne").doesNotExist());
    }

    @Test
    void doitTenirUnNumeroExterneBlancPourAbsent() throws Exception {
        // Arrange
        post(PARTENAIRES, DIST.replace("F-0042", "   ")).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(PARTENAIRES).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].numeroExterne").doesNotExist());
    }

    @Test
    void doitIndiquerLEmplacementDuPartenaireInscrit() throws Exception {
        // Act
        ResultActions reponse = post(PARTENAIRES, BOREALE);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                PARTENAIRES + "/" + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitRapporterLesChampsInvalidesDUneInscription() throws Exception {
        // Act
        ResultActions reponse = post(PARTENAIRES, "{\"code\": \"x y\", \"nom\": \"B\", \"nature\": \"TRAITEUR\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(contains("code", "nom", "nature")));
    }

    @Test
    void doitRefuserUnCodeDePartenaireDejaUtilise() throws Exception {
        // Arrange
        post(PARTENAIRES, BOREALE).andExpect(status().isCreated());

        // Act
        ResultActions reponse = post(PARTENAIRES, DIST.replace("DIST\"", "BOREALE\""));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("organisation.partenaire.code-deja-utilise"));
    }

    @Test
    void doitAffecterUnPrestataireAUnSiteEtLister() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String site = site("CAMP");
        String affectation = idCree(affecter(prestataire, site, "\"2026-01-01\""));

        // Act
        ResultActions reponse = mvc.perform(get(affectations(prestataire)).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(affectation))
                .andExpect(jsonPath("$[0].installationId").value(site)).andExpect(jsonPath("$[0].debut").value("2026-01-01"))
                .andExpect(jsonPath("$[0].etat").value("EN_COURS")).andExpect(jsonPath("$[0].estOuverte").value(true));
    }

    @Test
    void doitRefuserDAffecterUnFournisseur() throws Exception {
        // Arrange
        String fournisseur = idCree(post(PARTENAIRES, DIST));

        // Act
        ResultActions reponse = affecter(fournisseur, site("CAMP"), "\"2026-01-01\"");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("organisation.affectation.fournisseur"));
    }

    @Test
    void doitRefuserUneAffectationQuiEnChevaucheUneAutre() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String site = site("CAMP");
        affecter(prestataire, site, "\"2026-01-01\"").andExpect(status().isCreated());

        // Act
        ResultActions reponse = affecter(prestataire, site, "\"2026-06-01\"");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("organisation.affectation.chevauchement"));
    }

    @Test
    void doitRefuserParChampUneAffectationSansSiteNiDebut() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));

        // Act
        ResultActions reponse = post(affectations(prestataire), "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(contains("installationId", "debut")));
    }

    @Test
    void doitTerminerUneAffectationUneSeuleFois() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String affectation = idCree(affecter(prestataire, site("CAMP"), "\"2026-01-01\""));
        post(affectations(prestataire) + "/" + affectation + "/fin", "{\"date\": \"2026-09-01\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = post(affectations(prestataire) + "/" + affectation + "/fin", "{\"date\": \"2026-10-01\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("organisation.affectation.terminee"));
    }

    @Test
    void doitRendreIntrouvableLaFinDUneAffectationChargeeSousUnAutrePartenaire() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String affectation = idCree(affecter(prestataire, site("CAMP"), "\"2026-01-01\""));
        String autre = idCree(post(PARTENAIRES, BOREALE.replace("BOREALE\"", "AUTRE\"")));

        // Act
        ResultActions reponse = post(affectations(autre) + "/" + affectation + "/fin", "{\"date\": \"2026-09-01\"}");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("organisation.affectation.introuvable"));
    }

    @Test
    void doitRendreIntrouvableLaFinDUneAffectationDepuisUnAutreTenant() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String affectation = idCree(affecter(prestataire, site("CAMP"), "\"2026-01-01\""));
        String voisin = Jetons.porteur(UUID.randomUUID(), "organisation.lire", "organisation.administrer");

        // Act
        ResultActions reponse = mvc.perform(MockMvcRequestBuilders.post(affectations(prestataire) + "/" + affectation + "/fin")
                .header(HttpHeaders.AUTHORIZATION, voisin).contentType(MediaType.APPLICATION_JSON).content("{\"date\": \"2026-09-01\"}"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("organisation.affectation.introuvable"));
    }

    @Test
    void doitRendreIntrouvableUnPartenaireDUnAutreTenant() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));

        // Act
        ResultActions reponse = mvc.perform(get(affectations(prestataire))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "organisation.lire")));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("organisation.partenaire.introuvable"));
    }

    @Test
    void doitRefuserLeSiteDUnAutreTenant() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String voisin = Jetons.porteur(UUID.randomUUID(), "organisation.administrer");
        String siteVoisin = JsonPath.read(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/installations").header(HttpHeaders.AUTHORIZATION, voisin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"AILLEURS\", \"nom\": \"Site voisin\", \"activeDu\": \"2020-01-01\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");

        // Act
        ResultActions reponse = affecter(prestataire, siteVoisin, "\"2026-01-01\"");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("organisation.installation.introuvable"));
    }

    @Test
    void doitNeListerAucunPartenaireDUnAutreTenant() throws Exception {
        // Arrange
        post(PARTENAIRES, BOREALE).andExpect(status().isCreated());

        // Act
        ResultActions reponse = mvc.perform(get(PARTENAIRES)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "organisation.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitConsignerInscriptionAffectationEtFinAuJournal() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String affectation = idCree(affecter(prestataire, site("CAMP"), "\"2026-01-01\""));
        post(affectations(prestataire) + "/" + affectation + "/fin", "{\"date\": \"2026-09-01\"}").andExpect(status().isNoContent());

        // Act
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine IN ('organisation.partenaire.creer', 'organisation.affectation.creer', 'organisation.affectation.terminer')")
                .param(locataire).query(Long.class).single();

        // Assert
        assertThat(consignees).isEqualTo(3L);
    }

    @Test
    void doitConsignerLAffectationCreeeEtSaFinSousLeMemeObjet() throws Exception {
        // Arrange
        String prestataire = idCree(post(PARTENAIRES, BOREALE));
        String affectation = idCree(affecter(prestataire, site("CAMP"), "\"2026-01-01\""));
        post(affectations(prestataire) + "/" + affectation + "/fin", "{\"date\": \"2026-09-01\"}").andExpect(status().isNoContent());

        // Act
        Long consignees = proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND objet = ? AND domaine IN ('organisation.affectation.creer', 'organisation.affectation.terminer')")
                .param(locataire).param(affectation).query(Long.class).single();

        // Assert
        assertThat(consignees).isEqualTo(2L);
    }

    @Test
    void doitRefuserLInscriptionSansPermissionDAdministrer() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(MockMvcRequestBuilders.post(PARTENAIRES)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.lire"))
                .contentType(MediaType.APPLICATION_JSON).content(BOREALE));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String site(String code) throws Exception {
        return idCree(post("/api/v1/installations", "{\"code\": \"" + code + "\", \"nom\": \"Camp du lac\", \"activeDu\": \"2020-01-01\"}"));
    }

    private ResultActions affecter(String partenaire, String site, String debut) throws Exception {
        return post(affectations(partenaire), "{\"installationId\": \"" + site + "\", \"debut\": " + debut + "}");
    }

    private static String affectations(String partenaire) {
        return PARTENAIRES + "/" + partenaire + "/affectations";
    }

    private ResultActions post(String chemin, String corps) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(chemin)
                .header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
