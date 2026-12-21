package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.AviserParCourrielGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlertesEmis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.CourrielsAvisDemandes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.CanauxCourrielAvisMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Résumé par courriel des avis émis (VF-59, ADR 0186) : demandé dans une transaction propre ; un échec est avalé — les avis restent
 * lisibles — et journalisé avec le tenant et le type d'exception seulement, jamais une adresse ni un sujet.
 */
class AvisAlertesEmisEcouteurTest {

    private static final String ADRESSE = "chef@exemple.ca";

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-20T15:00:00Z"));
    private final CanauxCourrielAvisMemoire canaux = new CanauxCourrielAvisMemoire();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final TransactionsConsignees transactions = new TransactionsConsignees();
    private final JournalCapture journal = JournalCapture.de(AvisAlertesEmisEcouteur.class);

    /** Transactions ouvertes (propagation demandée) et leur issue, dans l'ordre. */
    private static final class TransactionsConsignees implements PlatformTransactionManager {

        private final List<String> journal = new ArrayList<>();

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            journal.add("propagation " + definition.getPropagationBehavior());
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus statut) {
            journal.add("validée");
        }

        @Override
        public void rollback(TransactionStatus statut) {
            journal.add("annulée");
        }
    }

    /** Adresses de l'identité ; en panne, l'exception cite l'adresse, comme le ferait un serveur de courriel. */
    private record Adresses(boolean enPanne) implements CourrielsNominatifs {

        @Override
        public Optional<String> courriel(LocataireId locataire, Acteur acteur) {
            return Optional.of(ADRESSE);
        }

        @Override
        public Map<String, String> courriels(LocataireId locataire, Set<String> sujets) {
            if (enPanne) {
                throw new IllegalStateException("lecture impossible de " + ADRESSE);
            }
            return Map.of("chef", ADRESSE);
        }
    }

    @BeforeEach
    void consentir() {
        CanalCourrielAvis canal = CanalCourrielAvis.applicationSeulement(UUID.randomUUID(), locataire, "chef");
        canal.consentir(horloge.maintenant(), LangueAvis.DEFAUT);
        canaux.enregistrer(canal);
    }

    @AfterEach
    void fermerLeJournal() {
        journal.close();
    }

    private AvisAlertesEmisEcouteur ecouteur(boolean enPanne) {
        return new AvisAlertesEmisEcouteur(new AviserParCourrielGestionnaire(canaux, new Adresses(enPanne), horloge, publies::add),
                transactions);
    }

    @Test
    void doitDemanderLeResumeDansUneTransactionPropre() {
        // Act
        ecouteur(false).aviser(new AvisAlertesEmis(locataire, Set.of("chef")));

        // Assert
        assertThat(publies).singleElement().isInstanceOf(CourrielsAvisDemandes.class);
        assertThat(transactions.journal).containsExactly("propagation " + TransactionDefinition.PROPAGATION_REQUIRES_NEW, "validée");
        assertThat(journal.lignes()).isEmpty();
    }

    @Test
    void doitAvalerUnEchecEtLeJournaliserSansRenseignementPersonnel() {
        // Act
        ecouteur(true).aviser(new AvisAlertesEmis(locataire, Set.of("chef")));

        // Assert
        assertThat(publies).isEmpty();
        assertThat(transactions.journal).endsWith("annulée");
        assertThat(journal.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Résumé des avis par courriel en échec pour le tenant "
                    + locataire.valeur() + " (IllegalStateException)");
            assertThat(ligne).extracting(ILoggingEvent::getThrowableProxy).isNull();
        });
    }
}
