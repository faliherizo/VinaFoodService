package ca.vinaitsolution.vinafoodservice.retention.infrastructure;

import ca.vinaitsolution.vinafoodservice.retention.doublure.ArchivageMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.PurgerGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.doublure.DureesRetentionMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.RegistrePurgesMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.RetentionFabrique;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.config.ConfigurationPlanificationRetention;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.planification.adaptateur.PurgePlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.proprietes.ProprietesRetention;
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
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Purge planifiée (MT-08 b, règle 2) : un passage par tenant actif de toutes les pages, chacun dans sa transaction ; cadence. */
class PurgePlanifieeTest {

    private final LocataireId premier = new LocataireId(UUID.randomUUID());
    private final LocataireId second = new LocataireId(UUID.randomUUID());
    private final DureesRetentionMemoire politiques = new DureesRetentionMemoire();
    private final List<LocataireId> purges = new ArrayList<>();
    private final TransactionsComptees transactions = new TransactionsComptees();
    private final PurgerGestionnaire purge = new PurgerGestionnaire(politiques, new PurgerGestionnaire.Operations((tenant, categorie, avant, limite) -> {
        purges.add(tenant);
        return 1;
    }, new ArchivageMemoire()), new RegistrePurgesMemoire(), new PurgerGestionnaire.Services(RetentionFabrique.horloge(), UUID::randomUUID));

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
    void doitPurgerChaqueTenantActifDeToutesLesPagesDansSaTransaction() {
        // Arrange
        politiques.enregistrer(new DureesRetention(premier, Map.of(CategorieRetention.NOTIFICATIONS, 30)));
        politiques.enregistrer(new DureesRetention(second, Map.of(CategorieRetention.NOTIFICATIONS, 30)));
        PurgePlanifieeAdaptateur planifiee = new PurgePlanifieeAdaptateur(pagination -> new Page<>(List.of(
                (pagination.page() == 1 ? premier : second).valeur().toString()), pagination.page(), 1, 2), purge,
                new TransactionTemplate(transactions));

        // Act
        planifiee.purger();

        // Assert
        // Par tenant : les notifications, le journal des accès (deux ans par défaut, VM-06), les avis d'alertes (90 jours, VF-56),
        // le journal des saisies (deux ans par défaut, VF-83).
        assertThat(purges).containsExactly(premier, premier, premier, premier, second, second, second, second);
        assertThat(transactions.validees).isEqualTo(2);
    }

    @Test
    void doitPlanifierLaPurgeALaCadenceConfiguree() {
        // Arrange
        ConfigurationPlanificationRetention configuration = new ConfigurationPlanificationRetention(pagination -> new Page<>(List.of(), 1, 1, 0),
                purge, transactions, new ProprietesRetention(true, Duration.ofMinutes(30)));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofMinutes(30)));
        assertThat(configuration.purgePlanifiee()).isNotNull();
        assertThat(new ProprietesRetention(false, null).intervalle()).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void doitServirLesTenantsSuivantsApresUnEchecImprevuEtLeJournaliserAvecSonTenant() {
        // Arrange
        politiques.enregistrer(new DureesRetention(second, Map.of(CategorieRetention.NOTIFICATIONS, 30)));
        PurgePlanifieeAdaptateur planifiee = new PurgePlanifieeAdaptateur(pagination -> new Page<>(List.of("pas-un-identifiant", second.valeur().toString()), 1,
                Pagination.TAILLE_MAXIMALE, 2), purge, new TransactionTemplate(transactions));
        JournalCapture capture = JournalCapture.de(PurgePlanifieeAdaptateur.class);

        // Act
        planifiee.purger();

        // Assert
        capture.close();
        assertThat(purges).containsExactly(second, second, second, second);
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.ERROR);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Purge en échec pour ce tenant");
            assertThat(ligne.getThrowableProxy()).isNotNull();
            assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.LOCATAIRE, "pas-un-identifiant");
        });
    }

    @Test
    void doitJournaliserEnAvertissementUneBaseIndisponible() {
        // Arrange
        PurgePlanifieeAdaptateur planifiee = new PurgePlanifieeAdaptateur(pagination -> new Page<>(List.of(premier.valeur().toString()), 1, 1, 1), purge,
                new TransactionTemplate(new BaseIndisponible()));
        JournalCapture capture = JournalCapture.de(PurgePlanifieeAdaptateur.class);

        // Act
        planifiee.purger();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Purge interrompue pour ce tenant : DataAccessResourceFailureException");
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
