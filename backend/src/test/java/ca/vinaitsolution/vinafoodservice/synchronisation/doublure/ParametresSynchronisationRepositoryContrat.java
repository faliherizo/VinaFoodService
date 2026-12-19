package ca.vinaitsolution.vinafoodservice.synchronisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite.ParametresSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.ParametresSynchronisationRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des paramètres de la synchronisation, exécuté contre la doublure et contre PostgreSQL (LSP, VF-40) : rien sans écriture ;
 * écriture sur la version lue ; une version dépassée est refusée en nommant l'auteur et l'instant de la version courante.
 */
public interface ParametresSynchronisationRepositoryContrat {

    Instant INSTANT = Instant.parse("2026-12-19T12:00:00Z").truncatedTo(ChronoUnit.MICROS);

    ParametresSynchronisationRepository parametres();

    /** Tenant de l'essai, inscrit au besoin. */
    LocataireId tenant();

    static ParametresSynchronisation remplaces(ParametresSynchronisation parametres, int heures, String auteur, Instant le) {
        parametres.remplacer(new DureeHorsLigne(heures), new Modification(parametres.revision().version(), new Acteur(auteur), le));
        return parametres;
    }

    @Test
    default void doitNeRienRendreSansEcriture() {
        // Act
        Optional<ParametresSynchronisation> lus = parametres().charger(tenant());

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    default void doitEcrirePuisRemplacerSurLaVersionLue() {
        // Arrange
        LocataireId locataire = tenant();
        parametres().enregistrer(remplaces(ParametresSynchronisation.parDefaut(locataire), 24, "admin-a", INSTANT),
                VersionAgregat.INITIALE);
        ParametresSynchronisation lus = parametres().charger(locataire).orElseThrow();

        // Act
        parametres().enregistrer(remplaces(lus, 12, "admin-b", INSTANT.plusSeconds(60)), new VersionAgregat(1));

        // Assert
        ParametresSynchronisation relus = parametres().charger(locataire).orElseThrow();
        assertThat(relus.duree()).isEqualTo(new DureeHorsLigne(12));
        assertThat(relus.revision().version().numero()).isEqualTo(2);
        assertThat(relus.revision().auteur()).contains(new Acteur("admin-b"));
        assertThat(relus.revision().le()).isEqualTo(INSTANT.plusSeconds(60));
    }

    @Test
    default void doitRefuserUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = tenant();
        parametres().enregistrer(remplaces(ParametresSynchronisation.parDefaut(locataire), 24, "admin-a", INSTANT),
                VersionAgregat.INITIALE);
        ParametresSynchronisation perime = remplaces(ParametresSynchronisation.parDefaut(locataire), 6, "admin-b", INSTANT);

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(perime, VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class, conflit -> {
            assertThat(conflit.sujetAuteur()).contains("admin-a");
            assertThat(conflit.modifieLe()).isEqualTo(INSTANT);
        });
        assertThat(parametres().charger(locataire).orElseThrow().duree()).isEqualTo(new DureeHorsLigne(24));
    }

    @Test
    default void doitIsolerLesTenants() {
        // Arrange
        parametres().enregistrer(remplaces(ParametresSynchronisation.parDefaut(tenant()), 24, "admin-a", INSTANT),
                VersionAgregat.INITIALE);

        // Act
        Optional<ParametresSynchronisation> autre = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(autre).isEmpty();
    }
}
