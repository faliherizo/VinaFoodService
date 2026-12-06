package ca.vinaitsolution.vinafoodservice.integration.infrastructure.planification;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesComptablesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ServirEchangesDusGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionBons;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.service.TirageListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.config.ConfigurationPlanificationEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.planification.adaptateur.EchangesPlanifiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesEchanges;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Passage planifié des échanges (ADR 0157) : chaque tenant actif de chaque page servi ; un échec n'arrête pas les suivants. */
class EchangesPlanifiesTest {

    private static final UUID EN_PANNE = UUID.fromString("0f28a5e0-0000-4000-8000-00000000dead");

    private final List<UUID> servis = new ArrayList<>();
    private final ServirEchangesDusGestionnaire service = new ServirEchangesDusGestionnaire(
            new ServirEchangesDusGestionnaire.Sources(connecteurs(), envois()), new TirageListesPrix(null, null, null, null),
            new ExpeditionBons(null, null, null, null), new HorlogeReglable(Instant.parse("2026-12-01T14:00:00Z")));
    private final ServirEchangesComptablesDusGestionnaire serviceComptable = new ServirEchangesComptablesDusGestionnaire(
            new ServirEchangesComptablesDusGestionnaire.Sources(doublure(ConnecteurComptableRepository.class),
                    doublure(EnvoiComptableRepository.class)), null, new ExpeditionComptable(null, null, null, null),
            new HorlogeReglable(Instant.parse("2026-12-01T14:00:00Z")));

    @Test
    void doitServirChaqueTenantActifDeToutesLesPages() {
        // Arrange
        UUID premier = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        EchangesPlanifiesAdaptateur planifies = new EchangesPlanifiesAdaptateur(pagination -> new Page<>(List.of(
                (pagination.page() == 1 ? premier : second).toString()), pagination.page(), 1, 2), service);

        // Act
        planifies.servir();

        // Assert
        assertThat(servis).containsExactly(premier, premier, second, second);
    }

    @Test
    void doitServirLesTenantsSuivantsApresUnEchecImprevuEtLeJournaliserSansContenu() {
        // Arrange
        UUID suivant = UUID.randomUUID();
        EchangesPlanifiesAdaptateur planifies = new EchangesPlanifiesAdaptateur(pagination -> new Page<>(List.of("pas-un-identifiant",
                suivant.toString()), 1, Pagination.TAILLE_MAXIMALE, 2), service);
        JournalCapture capture = JournalCapture.de(EchangesPlanifiesAdaptateur.class);

        // Act
        planifies.servir();

        // Assert
        capture.close();
        assertThat(servis).containsExactly(suivant, suivant);
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.ERROR);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Échanges en échec pour ce tenant : IllegalArgumentException");
            assertThat(ligne.getThrowableProxy()).isNull();
            assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.LOCATAIRE, "pas-un-identifiant");
        });
    }

    @Test
    void doitJournaliserEnAvertissementUneBaseIndisponible() {
        // Arrange
        EchangesPlanifiesAdaptateur planifies = new EchangesPlanifiesAdaptateur(pagination -> new Page<>(List.of(EN_PANNE.toString()), 1,
                1, 1), service);
        JournalCapture capture = JournalCapture.de(EchangesPlanifiesAdaptateur.class);

        // Act
        planifies.servir();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Échanges interrompus pour ce tenant : DataAccessResourceFailureException");
        });
    }

    @Test
    void doitPlanifierLePassageALaCadenceConfiguree() {
        // Arrange
        RepertoireLocatairesActifs aucun = pagination -> new Page<>(List.of(), 1, 1, 0);
        ConfigurationPlanificationEchanges configuration = new ConfigurationPlanificationEchanges(aucun, service, serviceComptable,
                new ProprietesEchanges(null, false, null, null, 0, true, Duration.ofSeconds(30)));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).hasSize(2)
                .allSatisfy(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofSeconds(30)));
    }

    @Test
    void doitServirLesEchangesComptablesDeChaqueTenantActif() {
        // Arrange
        UUID tenant = UUID.randomUUID();
        ConfigurationPlanificationEchanges configuration = new ConfigurationPlanificationEchanges(pagination -> new Page<>(
                List.of(tenant.toString()), 1, 1, 1), service, serviceComptable, new ProprietesEchanges(null, false, null, null, 0, true,
                Duration.ofSeconds(30)));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();
        configuration.configureTasks(registre);
        Runnable passageComptable = registre.getFixedDelayTaskList().getLast().getRunnable();

        // Act
        passageComptable.run();

        // Assert
        assertThat(servis).containsExactly(tenant, tenant);
    }

    /** Registre qui note le tenant servi à chaque réservation, ne rend rien d'échu et aucun connecteur. */
    @SuppressWarnings("unchecked")
    private <T> T doublure(Class<T> port) {
        return (T) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{port},
                (proxy, methode, arguments) -> methode.getReturnType() == Optional.class ? Optional.empty()
                        : reserver((LocataireId) arguments[0]));
    }

    /** Registre des connecteurs qui note le tenant servi et rien à tirer ; le tenant {@link #EN_PANNE} a sa base indisponible. */
    private ConnecteurRepository connecteurs() {
        return (ConnecteurRepository) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ConnecteurRepository.class},
                (proxy, methode, arguments) -> reserver((LocataireId) arguments[0]));
    }

    private EnvoiBonRepository envois() {
        return (EnvoiBonRepository) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{EnvoiBonRepository.class},
                (proxy, methode, arguments) -> reserver((LocataireId) arguments[0]));
    }

    private List<Object> reserver(LocataireId locataire) {
        if (locataire.valeur().equals(EN_PANNE)) {
            throw new DataAccessResourceFailureException("base indisponible");
        }
        servis.add(locataire.valeur());
        return List.of();
    }
}
