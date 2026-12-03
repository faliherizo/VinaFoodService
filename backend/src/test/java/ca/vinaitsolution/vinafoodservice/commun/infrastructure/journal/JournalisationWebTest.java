package ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Journal corrélé de bout en bout (MT-02 bis) : une commande réussie porte corrélation, tenant, sujet, opération et durée (CA-1) ;
 * une commande refusée est un INFO avec son code (CA-2) ; le contexte est vide après la requête (CA-4). Une commande appelée par
 * une autre (journalisation MT-05) a sa propre ligne, sous sa propre opération.
 */
class JournalisationWebTest extends IntegrationPostgres {

    private static final String DESTINATAIRES = "/api/v1/notifications/destinataires";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "notification.administrer");

    @Test
    void doitCorrelerLaLigneDUneCommandeTraiteeALaRequeteEtAuTenant() throws Exception {
        // Arrange
        JournalCapture capture = JournalCapture.de(JournalisationCommandesIntercepteur.class);

        // Act
        MvcResult reponse = envoyer("{\"destinataires\": {\"ALERTE_PORTEUR\": [\"vinafood@exemple.ca\"]}}");

        // Assert
        capture.close();
        ILoggingEvent ligne = capture.lignes().stream().filter(evenement -> "DefinirDestinatairesGestionnaire"
                .equals(evenement.getMDCPropertyMap().get(ContexteJournal.OPERATION))).findFirst().orElseThrow();
        assertThat(ligne.getLevel()).isEqualTo(Level.INFO);
        assertThat(ligne.getFormattedMessage()).startsWith("Commande traitée en ").endsWith(" ms").doesNotContain("vinafood@exemple.ca");
        assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.CORRELATION, reponse.getResponse().getHeader("X-Request-Id"))
                .containsEntry(ContexteJournal.LOCATAIRE, locataire.toString()).containsEntry(ContexteJournal.OPERATION,
                        "DefinirDestinatairesGestionnaire").containsKey(ContexteJournal.UTILISATEUR);
        assertThat(ContexteJournal.valeur(ContexteJournal.CORRELATION)).isEmpty();
        assertThat(ContexteJournal.valeur(ContexteJournal.LOCATAIRE)).isEmpty();
    }

    @Test
    void doitJournaliserUneCommandeRefuseeEnInfoAvecSonCode() throws Exception {
        // Arrange
        JournalCapture capture = JournalCapture.de(JournalisationCommandesIntercepteur.class);

        // Act
        envoyer("{\"destinataires\": {\"ALERTE_PORTEUR\": [\"pas-une-adresse\"]}}");

        // Assert
        capture.close();
        List<ILoggingEvent> lignes = capture.lignes();
        assertThat(lignes).last().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.INFO);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Commande refusée : commun.validation.invalide");
            assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.OPERATION, "DefinirDestinatairesGestionnaire");
        });
        assertThat(lignes).noneMatch(ligne -> ligne.getLevel() == Level.ERROR);
    }

    private MvcResult envoyer(String corps) throws Exception {
        return mvc.perform(post(DESTINATAIRES).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON)
                .content(corps)).andReturn();
    }
}
