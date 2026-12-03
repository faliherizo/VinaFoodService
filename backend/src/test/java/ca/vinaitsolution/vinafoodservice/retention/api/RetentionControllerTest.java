package ca.vinaitsolution.vinafoodservice.retention.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.PurgerCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.PurgerGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-08 b de bout en bout sur PostgreSQL réel : politique journalisée (MT-05), purge consignée et visible au registre (CA-1, CA-3),
 * durée hors bornes refusée sur son champ (CA-4), refus et tenants isolés (CA-T) ; MT-08 c : séjours clos archivés (CA-1), disposition
 * approuvée par une autre personne (CA-2), registre avec famille et opération (CA-3), archive réservée à sa permission.
 */
class RetentionControllerTest extends IntegrationPostgres {

    private static final String POLITIQUE = "/api/v1/retention/politique";
    private static final String DISPOSITIONS = "/api/v1/retention/dispositions";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "retention.administrer", "audit.configuration.lire");
    private final String approbatrice = Jetons.porteur(locataire, "retention.administrer", "retention.archives.lire");

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private PurgerGestionnaire purge;

    @Test
    void doitFixerLesDureesEtLesJournaliser() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, "{\"durees\": {\"NOTIFICATIONS\": 90, \"CONSULTATIONS_SENSIBLES\": 730}}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(administrateur, POLITIQUE).andExpect(jsonPath("$.durees.NOTIFICATIONS").value(90))
                .andExpect(jsonPath("$.durees.TRACES_MESSAGES").doesNotExist()).andExpect(jsonPath("$.categories", hasSize(7)))
                .andExpect(jsonPath("$.categories[3].minimum").value(365)).andExpect(jsonPath("$.categories[4].nom").value("JOURNAL_ACCES"))
                .andExpect(jsonPath("$.categories[4].famille").value("AUDIT")).andExpect(jsonPath("$.categories[5].famille").value("CLINIQUE"))
                .andExpect(jsonPath("$.categories[5].estProtegee").value(true)).andExpect(jsonPath("$.categories[6].nom").value("INTERVENTIONS")).andExpect(jsonPath("$.archivageMinimum").value(30));
        lire(administrateur, "/api/v1/audit/configuration?famille=retention.politique").andExpect(jsonPath("$.total").value(1));
        lire(Jetons.porteur(UUID.randomUUID(), "retention.administrer"), POLITIQUE).andExpect(jsonPath("$.durees").isEmpty());
    }

    @Test
    void doitConsignerUnePurgeNonVideAuRegistre() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"NOTIFICATIONS\": 30}}").andExpect(status().isNoContent());
        proprietaire().sql("INSERT INTO notification.notification (locataire_id, id, type, destinataire, statut, tentatives, preparee) "
                + "VALUES (:l, :id, 'ALERTE_PORTEUR', 'a@exemple.ca', 'ENVOYEE', 1, now() - interval '40 days')").param("l", locataire)
                .param("id", UUID.randomUUID()).update();

        // Act
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));

        // Assert
        lire(administrateur, "/api/v1/retention/purges").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].categorie").value("NOTIFICATIONS")).andExpect(jsonPath("$.elements[0].detruites").value(1));
        lire(Jetons.porteur(UUID.randomUUID(), "retention.administrer"), "/api/v1/retention/purges").andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserUneDureeHorsBornesOuNonAutorisee() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, "{\"durees\": {\"CONSULTATIONS_SENSIBLES\": 10, \"NOTIFICATIONS\": null}}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("durees.CONSULTATIONS_SENSIBLES"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("durees.NOTIFICATIONS"));
        envoyer(administrateur, "{}").andExpect(status().isNoContent());
        String autre = Jetons.porteur(locataire, "integration.lire");
        envoyer(autre, "{}").andExpect(status().isForbidden());
        lire(autre, "/api/v1/retention/purges").andExpect(status().isForbidden());
    }

    @Test
    void doitArchiverUnSejourClosPuisLeDisposerApresApprobationDUneAutrePersonne() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"SEJOURS_CLOS\": 365}, \"archivages\": {\"SEJOURS_CLOS\": 30}}").andExpect(status().isNoContent());
        UUID sejour = UUID.randomUUID();
        proprietaire().sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, sorti_le) "
                + "VALUES (?, ?, ?, ?, 'V-1', now() - interval '800 days', now() - interval '790 days')")
                .params(locataire, sejour, UUID.randomUUID(), UUID.randomUUID()).update();
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));
        proprietaire().sql("UPDATE archive.document SET archive_le = now() - interval '40 days' WHERE locataire_id = ?").param(locataire).update();
        String demande = JsonPath.read(mvc.perform(post(DISPOSITIONS).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"categorie\": \"SEJOURS_CLOS\"}")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        // Act
        ResultActions reponse = mvc.perform(post(DISPOSITIONS + "/" + demande + "/approbation").header(HttpHeaders.AUTHORIZATION, approbatrice));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.volume").value(1));
        lire(administrateur, "/api/v1/retention/purges").andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[*].operation", containsInAnyOrder("ARCHIVAGE", "DISPOSITION")))
                .andExpect(jsonPath("$.elements[*].famille", containsInAnyOrder("CLINIQUE", "CLINIQUE")));
        lire(administrateur, DISPOSITIONS).andExpect(jsonPath("$.elements[0].volume").value(1))
                .andExpect(jsonPath("$.elements[0].approuveePar").isNotEmpty());
        lire(approbatrice, "/api/v1/retention/archives").andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserLApprobationParLeDemandeurEtUneDispositionNonRequise() throws Exception {
        // Arrange
        String demande = JsonPath.read(mvc.perform(post(DISPOSITIONS).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"categorie\": \"SEJOURS_CLOS\"}")).andReturn().getResponse()
                .getContentAsString(), "$.id");

        // Act
        ResultActions reponse = mvc.perform(post(DISPOSITIONS + "/" + demande + "/approbation").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("retention.disposition.meme-personne"));
        mvc.perform(post(DISPOSITIONS).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON)
                .content("{\"categorie\": \"NOTIFICATIONS\"}")).andExpect(status().isUnprocessableContent());
        mvc.perform(post(DISPOSITIONS + "/" + UUID.randomUUID() + "/approbation").header(HttpHeaders.AUTHORIZATION, approbatrice))
                .andExpect(status().isNotFound());
    }

    @Test
    void doitListerEtConsulterUnSejourArchive() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"SEJOURS_CLOS\": 365}}").andExpect(status().isNoContent());
        proprietaire().sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, sorti_le) "
                + "VALUES (?, ?, ?, ?, 'V-ARCH', now() - interval '800 days', now() - interval '790 days')")
                .params(locataire, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()).update();
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));
        String document = JsonPath.read(lire(approbatrice, "/api/v1/retention/archives?categorie=SEJOURS_CLOS").andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].famille").value("CLINIQUE"))
                .andReturn().getResponse().getContentAsString(), "$.elements[0].id");

        // Act
        ResultActions reponse = lire(approbatrice, "/api/v1/retention/archives/" + document);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.document.categorie").value("SEJOURS_CLOS"))
                .andExpect(jsonPath("$.contenu").value(containsString("V-ARCH")));
    }

    @Test
    void doitReserverLArchiveASaPermission() throws Exception {
        // Act
        ResultActions reponse = lire(administrateur, "/api/v1/retention/archives");

        // Assert
        reponse.andExpect(status().isForbidden());
        lire(approbatrice, "/api/v1/retention/archives?categorie=SEJOURS_CLOS").andExpect(status().isOk());
        lire(approbatrice, "/api/v1/retention/archives/" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String corps) throws Exception {
        return mvc.perform(post(POLITIQUE).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
