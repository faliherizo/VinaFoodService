package ca.vinaitsolution.vinafoodservice.locataire.api;

import ca.vinaitsolution.vinafoodservice.portabilite.support.TenantExporte;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.GabaritsReferentiels;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.proprietes.ProprietesGabarit;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-09 b de bout en bout (console plateforme) : tenant actif refusé (CA-1), code erroné refusé (CA-5), approbation par le demandeur
 * refusée (CA-2), destruction approuvée attestée (CA-3), réactivation refusée et attestation consultable (CA-4), permission exigée.
 */
class DestructionLocataireControllerTest extends IntegrationPostgres {

    private static final String LOCATAIRES = "/api/v1/plateforme/locataires";
    private static final String MOTIF = "Fin du contrat signé par l'établissement";
    private final String demandeur = Jetons.porteurPlateformeSujet("operateur-a", "plateforme.locataires.lire", "plateforme.locataires.administrer",
            "plateforme.locataires.detruire");
    private final String approbateur = Jetons.porteurPlateformeSujet("operateur-b", "plateforme.locataires.lire",
            "plateforme.locataires.detruire");

    @Autowired
    private GabaritsReferentiels gabarits;

    @Autowired
    private ProprietesGabarit gabarit;

    @Test
    void doitDetruireApresApprobationParUneAutrePersonneEtLAttester() throws Exception {
        // Arrange
        String code = "d-" + UUID.randomUUID().toString().substring(0, 8);
        String id = inscrire(code);
        TenantExporte.preparer(mvc, UUID.fromString(id), "DEST85041299");
        envoyer(demandeur, LOCATAIRES + "/" + id + "/suspension", "{\"motif\": \"" + MOTIF + "\"}").andExpect(status().isNoContent());
        demander(id, MOTIF, code).andExpect(status().isCreated());
        envoyer(demandeur, LOCATAIRES + "/" + id + "/destruction/approbation", "{}").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("locataire.destruction-meme-personne"));

        // Act
        ResultActions reponse = envoyer(approbateur, LOCATAIRES + "/" + id + "/destruction/approbation", "{}");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.attestation.approbateur").value("operateur-b"))
                .andExpect(jsonPath("$.attestation.decompte['referentiel.catalogue']").value(catalogues() + 1))
                .andExpect(jsonPath("$.attestation.empreinte").value(org.hamcrest.Matchers.matchesPattern("[0-9a-f]{64}")));
        envoyer(demandeur, LOCATAIRES + "/" + id + "/reactivation", "{}").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("locataire.detruit"));
        mvc.perform(get(LOCATAIRES + "/" + id + "/destruction").header(HttpHeaders.AUTHORIZATION, approbateur))
                .andExpect(jsonPath("$.demandeur").value("operateur-a")).andExpect(jsonPath("$.attestation.total").isNumber());
    }

    @Test
    void doitRefuserUnTenantActifOuUnCodeErrone() throws Exception {
        // Arrange
        String code = "d-" + UUID.randomUUID().toString().substring(0, 8);
        String id = inscrire(code);

        // Act
        ResultActions actif = demander(id, MOTIF, code);

        // Assert
        actif.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("locataire.non-suspendu"));
        envoyer(demandeur, LOCATAIRES + "/" + id + "/suspension", "{\"motif\": \"" + MOTIF + "\"}").andExpect(status().isNoContent());
        demander(id, MOTIF, "mauvais-code").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("codeConfirmation"));
        mvc.perform(get(LOCATAIRES + "/" + id + "/destruction").header(HttpHeaders.AUTHORIZATION, demandeur)).andExpect(status().isNotFound());
    }

    @Test
    void doitExigerLaPermissionDeDestruction() throws Exception {
        // Arrange
        String sansDroit = Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer");

        // Act
        ResultActions reponse = envoyer(sansDroit, LOCATAIRES + "/" + UUID.randomUUID() + "/destruction", "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
        envoyer(Jetons.porteur(UUID.randomUUID(), "referentiel.lire"), LOCATAIRES + "/" + UUID.randomUUID() + "/destruction/approbation", "{}")
                .andExpect(status().isForbidden());
    }

    private String inscrire(String code) throws Exception {
        String corps = envoyer(demandeur, LOCATAIRES, "{\"code\": \"" + code + "\", \"nom\": \"Tenant à détruire\", \"languesActives\": [\"fr-CA\"], "
                + "\"fuseauHoraire\": \"America/Toronto\", \"administrateurInitial\": \"admin@exemple.ca\"}").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corps, "$.id");
    }

    private ResultActions demander(String id, String motif, String code) throws Exception {
        return envoyer(demandeur, LOCATAIRES + "/" + id + "/destruction", "{\"motif\": \"" + motif + "\", \"codeConfirmation\": \"" + code + "\"}");
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    /** Catalogues que le gabarit configuré donne à tout tenant inscrit (VF-00b), auxquels s'ajoute celui de l'export préparé. */
    private int catalogues() {
        return gabarits.charger(gabarit.gabarit()).orElseThrow().catalogues().size();
    }
}
