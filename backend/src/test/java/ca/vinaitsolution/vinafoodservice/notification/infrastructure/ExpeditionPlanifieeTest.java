package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.ExpedierNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationMemoire;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.config.ConfigurationPlanificationNotification;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.planification.adaptateur.ExpeditionPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ch.qos.logback.classic.Level;
import org.springframework.dao.DataAccessResourceFailureException;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;

/** Expédition planifiée (MT-08 a, règle 4) : un lot par tenant actif, chacun dans sa transaction ; cadence configurée. */
class ExpeditionPlanifieeTest {

    private final LocataireId premier = new LocataireId(UUID.randomUUID());
    private final LocataireId second = new LocataireId(UUID.randomUUID());
    private final NotificationMemoire notifications = new NotificationMemoire();
    private final List<String> destinataires = new ArrayList<>();
    private final TransactionsComptees transactions = new TransactionsComptees();
    private final ExpedierNotificationsGestionnaire expedition = new ExpedierNotificationsGestionnaire(notifications,
            (type, chemin, destinataire) -> new CourrielVue(destinataire, type, chemin), this::expedier, NotificationFabrique.horloge());

    /** Gestionnaire de transactions qui compte les validations. */
    private static final class TransactionsComptees implements PlatformTransactionManager {

        private int validees;

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            validees++;
        }

        @Override
        public void rollback(TransactionStatus status) {
            validees--;
        }
    }

    @Test
    void doitExpedierLesNotificationsDeChaqueTenantActifDeToutesLesPagesDansSaTransaction() {
        // Arrange
        notifications.ajouter(NotificationFabrique.preparee(premier, "un@exemple.ca", MAINTENANT));
        notifications.ajouter(NotificationFabrique.preparee(second, "deux@exemple.ca", MAINTENANT));
        ExpeditionPlanifieeAdaptateur planifiee = new ExpeditionPlanifieeAdaptateur(pagination -> new Page<>(List.of(
                (pagination.page() == 1 ? premier : second).valeur().toString()), pagination.page(), 1, 2), expedition,
                new TransactionTemplate(transactions));

        // Act
        planifiee.expedier();

        // Assert
        assertThat(destinataires).containsExactly("un@exemple.ca", "deux@exemple.ca");
        assertThat(transactions.validees).isEqualTo(2);
    }

    @Test
    void doitPlanifierLExpeditionALaCadenceConfiguree() {
        // Arrange
        ConfigurationPlanificationNotification configuration = new ConfigurationPlanificationNotification(pagination -> new Page<>(List.of(), 1, 1, 0), expedition,
                transactions,
                new ProprietesNotification("", "", true, Duration.ofSeconds(10)));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofSeconds(10)));
        assertThat(configuration.expeditionPlanifiee()).isNotNull();
    }

    private ExpediteurCourriel.Resultat expedier(CourrielVue courriel) {
        destinataires.add(courriel.destinataire());
        return ExpediteurCourriel.Resultat.ENVOYE;
    }

    @Test
    void doitServirLesTenantsSuivantsApresUnEchecImprevuEtLeJournaliserAvecSonTenant() {
        // Arrange
        notifications.ajouter(NotificationFabrique.preparee(second, "deux@exemple.ca", MAINTENANT));
        ExpeditionPlanifieeAdaptateur planifiee = new ExpeditionPlanifieeAdaptateur(pagination -> new Page<>(List.of("pas-un-identifiant", second.valeur().toString()), 1,
                Pagination.TAILLE_MAXIMALE, 2), expedition, new TransactionTemplate(transactions));
        JournalCapture capture = JournalCapture.de(ExpeditionPlanifieeAdaptateur.class);

        // Act
        planifiee.expedier();

        // Assert
        capture.close();
        assertThat(destinataires).containsExactly("deux@exemple.ca");
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.ERROR);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Expédition en échec pour ce tenant");
            assertThat(ligne.getThrowableProxy()).isNotNull();
            assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.LOCATAIRE, "pas-un-identifiant");
        });
    }

    @Test
    void doitJournaliserEnAvertissementUneBaseIndisponible() {
        // Arrange
        ExpeditionPlanifieeAdaptateur planifiee = new ExpeditionPlanifieeAdaptateur(pagination -> new Page<>(List.of(premier.valeur().toString()), 1, 1, 1), expedition,
                new TransactionTemplate(new BaseIndisponible()));
        JournalCapture capture = JournalCapture.de(ExpeditionPlanifieeAdaptateur.class);

        // Act
        planifiee.expedier();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Expédition interrompue pour ce tenant : DataAccessResourceFailureException");
            assertThat(ligne.getThrowableProxy()).isNull();
        });
    }

    /** Gestionnaire de transactions dont la base est indisponible. */
    private static final class BaseIndisponible implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            throw new DataAccessResourceFailureException("base indisponible");
        }

        @Override
        public void commit(TransactionStatus status) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void rollback(TransactionStatus status) {
            throw new UnsupportedOperationException();
        }
    }
}
