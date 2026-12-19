package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.planification;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.PurgerJournalClesGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.config.ConfigurationPlanificationSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.planification.adaptateur.PurgeJournalClesPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.proprietes.ProprietesSynchronisation;
import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Purge planifiée du journal des clés (VF-40, ADR 0168) : chaque tenant actif de chaque page purgé ; un échec n'arrête pas les suivants. */
class PurgeJournalClesPlanifieeTest {

    private static final UUID EN_PANNE = UUID.fromString("0f28a5e0-0000-4000-8000-00000000dead");

    private final List<UUID> purges = new ArrayList<>();
    private final OperationsSynchroniseesRepository journal = new OperationsSynchroniseesRepository() {
        @Override
        public boolean reserver(LocataireId locataire, OperationRecue operation) {
            return true;
        }

        @Override
        public int purger(LocataireId locataire, Instant avant, int borne) {
            if (locataire.valeur().equals(EN_PANNE)) {
                throw new DataAccessResourceFailureException("base indisponible");
            }
            purges.add(locataire.valeur());
            return 0;
        }
    };
    private final PurgerJournalClesGestionnaire purge = new PurgerJournalClesGestionnaire(journal, locataire -> Optional.empty(),
            new HorlogeReglable(Instant.parse("2026-12-19T12:00:00Z")));

    @Test
    void doitPurgerChaqueTenantActifDeToutesLesPages() {
        // Arrange
        UUID premier = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PurgeJournalClesPlanifieeAdaptateur planifiee = new PurgeJournalClesPlanifieeAdaptateur(pagination -> new Page<>(List.of(
                (pagination.page() == 1 ? premier : second).toString()), pagination.page(), 1, 2), purge);

        // Act
        planifiee.purger();

        // Assert
        assertThat(purges).containsExactly(premier, second);
    }

    @Test
    void doitPurgerLesTenantsSuivantsApresUnEchecImprevuEtLeJournaliserSansContenu() {
        // Arrange
        UUID suivant = UUID.randomUUID();
        PurgeJournalClesPlanifieeAdaptateur planifiee = new PurgeJournalClesPlanifieeAdaptateur(pagination -> new Page<>(List.of(
                "pas-un-identifiant", suivant.toString()), 1, Pagination.TAILLE_MAXIMALE, 2), purge);
        JournalCapture capture = JournalCapture.de(PurgeJournalClesPlanifieeAdaptateur.class);

        // Act
        planifiee.purger();

        // Assert
        capture.close();
        assertThat(purges).containsExactly(suivant);
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.ERROR);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Purge du journal des clés en échec pour ce tenant : IllegalArgumentException");
            assertThat(ligne.getThrowableProxy()).isNull();
            assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.LOCATAIRE, "pas-un-identifiant");
        });
    }

    @Test
    void doitJournaliserEnAvertissementUneBaseIndisponible() {
        // Arrange
        PurgeJournalClesPlanifieeAdaptateur planifiee = new PurgeJournalClesPlanifieeAdaptateur(pagination -> new Page<>(List.of(
                EN_PANNE.toString()), 1, 1, 1), purge);
        JournalCapture capture = JournalCapture.de(PurgeJournalClesPlanifieeAdaptateur.class);

        // Act
        planifiee.purger();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage())
                    .isEqualTo("Purge du journal des clés interrompue pour ce tenant : DataAccessResourceFailureException");
        });
    }

    @Test
    void doitPlanifierLaPurgeALaCadenceConfigureeEtUneHeureParDefaut() {
        // Arrange
        UUID tenant = UUID.randomUUID();
        RepertoireLocatairesActifs actifs = pagination -> new Page<>(List.of(tenant.toString()), 1, 1, 1);
        ConfigurationPlanificationSynchronisation configuration = new ConfigurationPlanificationSynchronisation(actifs, purge,
                new ProprietesSynchronisation(true, Duration.ofMinutes(10)));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        configuration.configureTasks(registre);

        // Act
        registre.getFixedDelayTaskList().getFirst().getRunnable().run();

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofMinutes(10)));
        assertThat(purges).containsExactly(tenant);
        assertThat(configuration.purgeJournalClesPlanifiee()).isNotNull();
        assertThat(new ProprietesSynchronisation(false, null).intervalle()).isEqualTo(Duration.ofHours(1));
    }
}
