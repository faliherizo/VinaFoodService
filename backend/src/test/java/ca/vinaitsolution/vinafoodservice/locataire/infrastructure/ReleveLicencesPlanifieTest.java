package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReleverLicencesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RegistreLocatairesMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RelevesLicencesMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.config.ConfigurationPlanificationLicences;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.planification.adaptateur.ReleveLicencesPlanifieAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesLicences;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Relevé planifié des licences (ENF-16, ADR 0114) : un relevé par tenant actif de toutes les pages, chacun dans sa transaction ; un
 * tenant en échec n'arrête pas les suivants ; un second passage le même jour n'ajoute rien ; cadence configurée.
 */
class ReleveLicencesPlanifieTest {

    private final RegistreLocatairesMemoire registre = new RegistreLocatairesMemoire();
    private final RelevesLicencesMemoire releves = new RelevesLicencesMemoire();
    private final TransactionsComptees transactions = new TransactionsComptees();
    private final ReleverLicencesGestionnaire relever = new ReleverLicencesGestionnaire(registre,
            new ReleverLicencesGestionnaire.Mesures(locataire -> 7, (locataire, jour) -> 2), releves,
            new HorlogeReglable(Instant.parse("2026-03-03T06:00:00Z")));
    private final LocataireId premier = registre.inscrire("premier", true);
    private final LocataireId second = registre.inscrire("second", true);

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

    private ReleveLicencesPlanifieAdaptateur planifie(List<String> premierePage, List<String> secondePage,
                                                      PlatformTransactionManager gestionnaire) {
        return new ReleveLicencesPlanifieAdaptateur(pagination -> new Page<>(pagination.page() == 1 ? premierePage : secondePage,
                pagination.page(), 1, 2), relever, new TransactionTemplate(gestionnaire));
    }

    private long nombreDeReleves(LocataireId locataire) {
        return releves.releves(locataire, IntervalleReleves.saisi(null, null), new Pagination(1, 20)).total();
    }

    @Test
    void doitReleverChaqueTenantActifDeToutesLesPagesDansSaTransaction() {
        // Arrange
        ReleveLicencesPlanifieAdaptateur planifie = planifie(List.of(premier.valeur().toString()), List.of(second.valeur().toString()),
                transactions);

        // Act
        planifie.relever();

        // Assert
        assertThat(List.of(nombreDeReleves(premier), nombreDeReleves(second))).containsExactly(1L, 1L);
        assertThat(transactions.validees).isEqualTo(2);
    }

    @Test
    void doitNeRienAjouterAUnSecondPassageLeMemeJour() {
        // Arrange
        ReleveLicencesPlanifieAdaptateur planifie = planifie(List.of(premier.valeur().toString()), List.of(), transactions);
        planifie.relever();

        // Act
        planifie.relever();

        // Assert
        assertThat(releves.releves(premier, IntervalleReleves.saisi(null, null), new Pagination(1, 20)).elements())
                .extracting(ReleveLicencesVue::utilisateursActifs).containsExactly(7L);
    }

    @Test
    void doitServirLesTenantsSuivantsApresUnEchecImprevuEtLeJournaliserAvecSonTenant() {
        // Arrange
        ReleveLicencesPlanifieAdaptateur planifie = planifie(List.of("pas-un-identifiant", second.valeur().toString()), List.of(),
                transactions);
        JournalCapture capture = JournalCapture.de(ReleveLicencesPlanifieAdaptateur.class);

        // Act
        planifie.relever();

        // Assert
        capture.close();
        assertThat(nombreDeReleves(second)).isEqualTo(1);
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.ERROR);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Relevé des licences en échec pour ce tenant : IllegalArgumentException");
            assertThat(ligne.getThrowableProxy()).isNull();
            assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.LOCATAIRE, "pas-un-identifiant");
        });
    }

    @Test
    void doitJournaliserEnAvertissementUneBaseIndisponible() {
        // Arrange
        ReleveLicencesPlanifieAdaptateur planifie = planifie(List.of(premier.valeur().toString()), List.of(), new BaseIndisponible());
        JournalCapture capture = JournalCapture.de(ReleveLicencesPlanifieAdaptateur.class);

        // Act
        planifie.relever();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage())
                    .isEqualTo("Relevé des licences interrompu pour ce tenant : DataAccessResourceFailureException");
            assertThat(ligne.getThrowableProxy()).isNull();
        });
    }

    @Test
    void doitPlanifierLeReleveALaCadenceConfiguree() {
        // Arrange
        ConfigurationPlanificationLicences configuration = new ConfigurationPlanificationLicences(
                pagination -> new Page<>(List.of(), 1, 1, 0), relever, transactions, new ProprietesLicences(true, Duration.ofMinutes(30)));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofMinutes(30)));
        assertThat(configuration.releveLicencesPlanifie()).isNotNull();
    }

    @Test
    void doitReleverChaqueHeureParDefaut() {
        // Act
        ProprietesLicences proprietes = new ProprietesLicences(false, null);

        // Assert
        assertThat(proprietes.intervalle()).isEqualTo(Duration.ofHours(1));
    }
}
