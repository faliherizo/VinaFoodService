package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAbonnements;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.planification.adaptateur.AvisAlertesPlanifiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes.ProprietesAvisAlertes;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Passage planifié des avis d'alertes (VF-50) : chaque tenant actif servi, un échec n'arrête pas les suivants ; cadence réglable. */
class PlanificationAvisAlertesTest {

    private static final String DEFAILLANT = "00000000-0000-0000-0000-000000000050";

    @Test
    void doitServirChaqueTenantActifDeToutesLesPagesSansQuUnEchecArreteLesSuivants() {
        // Arrange
        List<String> premiers = IntStream.range(0, Pagination.TAILLE_MAXIMALE).mapToObj(rang -> UUID.randomUUID().toString()).toList();
        List<String> pages = new ArrayList<>();
        List<LocataireId> servis = new ArrayList<>();
        AvisAlertesPlanifiesAdaptateur avis = new AvisAlertesPlanifiesAdaptateur(pagination -> {
            pages.add(pagination.page() + "/" + pagination.taille());
            List<String> elements = pagination.page() == 1 ? premiers : List.of(DEFAILLANT, premiers.getFirst());
            return new Page<>(elements, pagination.page(), pagination.taille(), Pagination.TAILLE_MAXIMALE + 2L);
        }, locataire -> servis.add(Optional.of(locataire).filter(servi -> !servi.valeur().toString().equals(DEFAILLANT))
                .orElseThrow(() -> new IllegalStateException("panne"))));

        // Act
        avis.servir();

        // Assert
        assertThat(pages).containsExactly("1/100", "2/100");
        assertThat(servis).hasSize(Pagination.TAILLE_MAXIMALE + 1)
                .noneMatch(locataire -> locataire.valeur().toString().equals(DEFAILLANT));
    }

    @Test
    void doitPlanifierLePassageAIntervalleFixe() {
        // Arrange
        BancAbonnements banc = new BancAbonnements(new BancAlertes());
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();
        ConfigurationPlanificationAvisAlertes configuration = configuration(banc);

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofSeconds(30)));
    }

    @Test
    void doitParcourirLesTenantsActifsAChaquePassage() {
        // Arrange
        BancAbonnements banc = new BancAbonnements(new BancAlertes());
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();
        configuration(banc).configureTasks(registre);
        Runnable passage = registre.getFixedDelayTaskList().getFirst().getRunnable();

        // Act
        passage.run();

        // Assert
        assertThat(banc.calculs).isZero();
    }

    @Test
    void doitRamenerUnIntervalleAbsentNulOuNegatifAQuinzeMinutes() {
        // Act
        List<ProprietesAvisAlertes> proprietes = List.of(new ProprietesAvisAlertes(true, null), new ProprietesAvisAlertes(true, Duration.ZERO),
                new ProprietesAvisAlertes(false, Duration.ofSeconds(-1)));

        // Assert
        assertThat(proprietes).extracting(ProprietesAvisAlertes::intervalle).containsOnly(Duration.ofMinutes(15));
    }

    private static ConfigurationPlanificationAvisAlertes configuration(BancAbonnements banc) {
        return new ConfigurationPlanificationAvisAlertes(
                pagination -> new Page<>(List.of(banc.alertes.locataire.valeur().toString()), 1, pagination.taille(), 1), banc.emettre(),
                new ProprietesAvisAlertes(true, Duration.ofSeconds(30)));
    }
}
