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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-08 b de bout en bout sur PostgreSQL réel : politique journalisée (MT-05), purge consignée et visible au registre (CA-1, CA-3),
 * durée hors bornes refusée sur son champ (CA-4), refus et tenants isolés (CA-T) ; MT-08 c : événements de sécurité clos archivés (CA-1), disposition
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
                .andExpect(jsonPath("$.durees.JOURNAL_ACCES").doesNotExist()).andExpect(jsonPath("$.categories", hasSize(6)))
                .andExpect(jsonPath("$.categories[0].nom").value("EVENEMENTS_SECURITE")).andExpect(jsonPath("$.categories[0].famille").value("SECURITE"))
                .andExpect(jsonPath("$.categories[0].estProtegee").value(true)).andExpect(jsonPath("$.categories[2].minimum").value(365))
                .andExpect(jsonPath("$.categories[3].nom").value("JOURNAL_ACCES")).andExpect(jsonPath("$.categories[3].famille").value("AUDIT"))
                .andExpect(jsonPath("$.categories[4].nom").value("AVIS_ALERTES")).andExpect(jsonPath("$.categories[4].minimum").value(7))
                .andExpect(jsonPath("$.categories[5].nom").value("JOURNAL_SAISIES")).andExpect(jsonPath("$.categories[5].famille").value("AUDIT"))
                .andExpect(jsonPath("$.categories[5].minimum").value(365)).andExpect(jsonPath("$.categories[5].maximum").value(3650))
                .andExpect(jsonPath("$.archivageMinimum").value(30));
        lire(administrateur, "/api/v1/audit/configuration?famille=retention.politique").andExpect(jsonPath("$.total").value(1));
        lire(Jetons.porteur(UUID.randomUUID(), "retention.administrer"), POLITIQUE).andExpect(jsonPath("$.durees").isEmpty());
    }

    @Test
    void doitPurgerSansDureeFixeeLesAvisDAlertesDePlusDeQuatreVingtDixJoursDuSeulTenant() throws Exception {
        // Arrange
        UUID autre = UUID.randomUUID();
        avis(locataire, 100);
        avis(locataire, 10);
        avis(autre, 100);

        // Act
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));

        // Assert
        lire(administrateur, "/api/v1/retention/purges").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].categorie").value("AVIS_ALERTES"))
                .andExpect(jsonPath("$.elements[0].famille").value("ADMINISTRATIVE")).andExpect(jsonPath("$.elements[0].detruites").value(1));
        assertThat(compterAvis(locataire)).isEqualTo(1);
        assertThat(compterAvis(autre)).isEqualTo(1);
    }

    @Test
    void doitGarderLesAvisDAlertesSelonLaDureeDuTenant() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"AVIS_ALERTES\": 365}}").andExpect(status().isNoContent());
        avis(locataire, 100);

        // Act
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));

        // Assert
        assertThat(compterAvis(locataire)).isEqualTo(1);
        envoyer(administrateur, "{\"durees\": {\"AVIS_ALERTES\": 6}}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("durees.AVIS_ALERTES"));
    }

    @Test
    void doitPurgerSansDureeFixeeLesTracesDuJournalDesSaisiesDePlusDeDeuxAnsDuSeulTenant() throws Exception {
        // Arrange
        UUID autre = UUID.randomUUID();
        trace(locataire, 731);
        trace(locataire, 729);
        trace(autre, 731);

        // Act
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));

        // Assert
        lire(administrateur, "/api/v1/retention/purges").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].categorie").value("JOURNAL_SAISIES"))
                .andExpect(jsonPath("$.elements[0].famille").value("AUDIT")).andExpect(jsonPath("$.elements[0].detruites").value(1));
        assertThat(compterTraces(locataire)).isEqualTo(1);
        assertThat(compterTraces(autre)).isEqualTo(1);
    }

    @Test
    void doitGarderLeJournalDesSaisiesSelonLaDureeDuTenantDansSesBornes() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"JOURNAL_SAISIES\": 1095}}").andExpect(status().isNoContent());
        trace(locataire, 800);

        // Act
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));

        // Assert
        assertThat(compterTraces(locataire)).isEqualTo(1);
    }

    @Test
    void doitRefuserUneDureeDuJournalDesSaisiesSousSonMinimumDUnAn() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, "{\"durees\": {\"JOURNAL_SAISIES\": 364}}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("durees.JOURNAL_SAISIES"));
    }

    @Test
    void doitConsignerUnePurgeNonVideAuRegistre() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"NOTIFICATIONS\": 30}}").andExpect(status().isNoContent());
        proprietaire().sql("INSERT INTO notification.notification (locataire_id, id, type, destinataire, statut, tentatives, preparee) "
                + "VALUES (:l, :id, 'EVENEMENT_SECURITE', 'a@exemple.ca', 'ENVOYEE', 1, now() - interval '40 days')").param("l", locataire)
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
        String autre = Jetons.porteur(locataire, "organisation.lire");
        envoyer(autre, "{}").andExpect(status().isForbidden());
        lire(autre, "/api/v1/retention/purges").andExpect(status().isForbidden());
    }

    @Test
    void doitArchiverUnEvenementClosPuisLeDisposerApresApprobationDUneAutrePersonne() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"EVENEMENTS_SECURITE\": 365}, \"archivages\": {\"EVENEMENTS_SECURITE\": 30}}").andExpect(status().isNoContent());
        evenementClos("sans suite");
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));
        proprietaire().sql("UPDATE archive.document SET archive_le = now() - interval '40 days' WHERE locataire_id = ?").param(locataire).update();
        String demande = JsonPath.read(mvc.perform(post(DISPOSITIONS).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"categorie\": \"EVENEMENTS_SECURITE\"}")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");

        // Act
        ResultActions reponse = mvc.perform(post(DISPOSITIONS + "/" + demande + "/approbation").header(HttpHeaders.AUTHORIZATION, approbatrice));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.volume").value(1));
        lire(administrateur, "/api/v1/retention/purges").andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[*].operation", containsInAnyOrder("ARCHIVAGE", "DISPOSITION")))
                .andExpect(jsonPath("$.elements[*].famille", containsInAnyOrder("SECURITE", "SECURITE")));
        lire(administrateur, DISPOSITIONS).andExpect(jsonPath("$.elements[0].volume").value(1))
                .andExpect(jsonPath("$.elements[0].approuveePar").isNotEmpty());
        lire(approbatrice, "/api/v1/retention/archives").andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserLApprobationParLeDemandeurEtUneDispositionNonRequise() throws Exception {
        // Arrange
        String demande = JsonPath.read(mvc.perform(post(DISPOSITIONS).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"categorie\": \"EVENEMENTS_SECURITE\"}")).andReturn().getResponse()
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
    void doitListerEtConsulterUnEvenementArchive() throws Exception {
        // Arrange
        envoyer(administrateur, "{\"durees\": {\"EVENEMENTS_SECURITE\": 365}}").andExpect(status().isNoContent());
        evenementClos("RAPPORT-ARCHIVE");
        transaction.executeWithoutResult(etat -> purge.traiter(new PurgerCommande(new LocataireId(locataire))));
        String document = JsonPath.read(lire(approbatrice, "/api/v1/retention/archives?categorie=EVENEMENTS_SECURITE").andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].famille").value("SECURITE"))
                .andReturn().getResponse().getContentAsString(), "$.elements[0].id");

        // Act
        ResultActions reponse = lire(approbatrice, "/api/v1/retention/archives/" + document);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.document.categorie").value("EVENEMENTS_SECURITE"))
                .andExpect(jsonPath("$.contenu").value(containsString("RAPPORT-ARCHIVE")));
    }

    @Test
    void doitReserverLArchiveASaPermission() throws Exception {
        // Act
        ResultActions reponse = lire(administrateur, "/api/v1/retention/archives");

        // Assert
        reponse.andExpect(status().isForbidden());
        lire(approbatrice, "/api/v1/retention/archives?categorie=EVENEMENTS_SECURITE").andExpect(status().isOk());
        lire(approbatrice, "/api/v1/retention/archives/" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    private void evenementClos(String conclusion) {
        proprietaire().sql("INSERT INTO incident.evenement_securite (locataire_id, id, nature, acteur_en_cause, signale_le, rubriques, "
                + "rapport, clos_le) VALUES (?, ?, 'ACCES_ANORMAL', 'jtremblay', now() - interval '800 days', '{}'::jsonb, "
                + "jsonb_build_object('conclusion', ?::text), now() - interval '790 days')").params(locataire, UUID.randomUUID(), conclusion)
                .update();
    }

    private void avis(UUID tenant, int jours) {
        proprietaire().sql("INSERT INTO pilotage.avis_alerte (locataire_id, id, destinataire, cle, type, site_id, emis_le) "
                + "VALUES (:l, :id, 'jtremblay', :cle, 'DATE_LIMITE', :site, now() - make_interval(days => :j))").param("l", tenant)
                .param("id", UUID.randomUUID()).param("cle", "DATE_LIMITE:" + UUID.randomUUID()).param("site", UUID.randomUUID())
                .param("j", jours).update();
    }

    private long compterAvis(UUID tenant) {
        return proprietaire().sql("SELECT count(*) FROM pilotage.avis_alerte WHERE locataire_id = :l").param("l", tenant)
                .query(Long.class).single();
    }

    private void trace(UUID tenant, int jours) {
        proprietaire().sql("INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, contenu, auteur, saisie_le) "
                + "VALUES (:l, :id, 'prevision.presence-reelle', :o, :s, current_date, 143, '{}'::jsonb, 'jtremblay', "
                + "now() - make_interval(days => :j))").param("l", tenant).param("id", UUID.randomUUID()).param("o", "objet-" + UUID.randomUUID())
                .param("s", UUID.randomUUID()).param("j", jours).update();
    }

    private long compterTraces(UUID tenant) {
        return proprietaire().sql("SELECT count(*) FROM audit.trace_saisie WHERE locataire_id = :l").param("l", tenant)
                .query(Long.class).single();
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String corps) throws Exception {
        return mvc.perform(post(POLITIQUE).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
