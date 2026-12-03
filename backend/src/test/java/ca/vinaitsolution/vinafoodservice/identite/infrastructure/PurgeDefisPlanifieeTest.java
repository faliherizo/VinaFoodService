package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.SecondFacteurMemoire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.config.ConfigurationPurgeDefis;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.planification.adaptateur.PurgeDefisPlanifieeAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.JournalCapture;
import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Purge planifiée des défis du second facteur échus (ADR 0045) : chaque tenant actif de chaque page, un tenant en échec n'arrête rien. */
class PurgeDefisPlanifieeTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-28T15:00:00Z");

    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final SecondFacteurMemoire defis = new SecondFacteurMemoire();
    private final LocataireId premier = new LocataireId(UUID.randomUUID());
    private final LocataireId second = new LocataireId(UUID.randomUUID());

    private void defi(LocataireId locataire, String lettre, Instant emis) {
        defis.enregistrer(DefiSecondFacteur.emettre(locataire, lettre.repeat(64),
                new DefiSecondFacteur.Porteur(new UtilisateurId(UUID.randomUUID()), MethodeAuthentification.LOCALE, 0), emis));
    }

    @Test
    void doitRetirerLesDefisEchusDeChaqueTenantDeToutesLesPagesEtGarderLesValables() {
        // Arrange
        defi(premier, "a", MAINTENANT.minus(Duration.ofHours(1)));
        defi(second, "b", MAINTENANT.minus(Duration.ofHours(1)));
        defi(second, "c", MAINTENANT);
        PurgeDefisPlanifieeAdaptateur purge = new PurgeDefisPlanifieeAdaptateur(pagination -> new Page<>(List.of(
                (pagination.page() == 1 ? premier : second).valeur().toString()), pagination.page(), 1, 2), defis, horloge);

        // Act
        int retires = purge.purger();

        // Assert
        assertThat(retires).isEqualTo(2);
        assertThat(defis.defisEnCours()).isEqualTo(1);
        assertThat(defis.chargerPourModification(second, "c".repeat(64))).isPresent();
    }

    @Test
    void doitServirLesTenantsSuivantsApresUnEchecEtLeJournaliser() {
        // Arrange
        defi(second, "b", MAINTENANT.minus(Duration.ofHours(1)));
        PurgeDefisPlanifieeAdaptateur purge = new PurgeDefisPlanifieeAdaptateur(pagination -> new Page<>(List.of("pas-un-identifiant",
                second.valeur().toString()), 1, Pagination.TAILLE_MAXIMALE, 2), defis, horloge);
        JournalCapture capture = JournalCapture.de(PurgeDefisPlanifieeAdaptateur.class);

        // Act
        int retires = purge.purger();

        // Assert
        capture.close();
        assertThat(retires).isEqualTo(1);
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.getLevel()).isEqualTo(Level.ERROR));
    }

    @Test
    void doitJournaliserEnAvertissementUneBaseIndisponible() {
        // Arrange
        PurgeDefisPlanifieeAdaptateur purge = new PurgeDefisPlanifieeAdaptateur(pagination -> new Page<>(List.of(
                premier.valeur().toString()), 1, 1, 1), new EnPanne(), horloge);
        JournalCapture capture = JournalCapture.de(PurgeDefisPlanifieeAdaptateur.class);

        // Act
        int retires = purge.purger();

        // Assert
        capture.close();
        assertThat(retires).isZero();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.getLevel()).isEqualTo(Level.WARN));
    }

    @Test
    void doitPlanifierLaPurgeToutesLesQuinzeMinutes() {
        // Arrange
        ConfigurationPurgeDefis configuration = new ConfigurationPurgeDefis(pagination -> new Page<>(List.of(), 1, 1, 0), defis, horloge);
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofMinutes(15)));
        assertThat(configuration.purgeDefisPlanifiee()).isNotNull();
    }

    /** Dépôt dont la base ne répond plus. */
    private static final class EnPanne implements DefiSecondFacteurRepository {

        @Override
        public void enregistrer(DefiSecondFacteur defi) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<DefiSecondFacteur> chargerPourModification(LocataireId locataire, String empreinte) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void supprimer(LocataireId locataire, String empreinte) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int supprimerEchus(LocataireId locataire, Instant avant, int limite) {
            throw new DataAccessResourceFailureException("base indisponible");
        }
    }
}
