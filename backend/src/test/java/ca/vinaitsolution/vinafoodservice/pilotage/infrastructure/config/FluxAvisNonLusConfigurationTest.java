package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstancesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AvisAlertesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.RecepteurFluxMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes.ProprietesFluxAvis;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Réglages du flux du compteur (VF-77, ADR 0194) : valeurs par défaut, et battement planifié à la cadence réglée. */
class FluxAvisNonLusConfigurationTest {

    private final ConfigurationFluxAvisNonLus configuration = new ConfigurationFluxAvisNonLus();

    @Test
    void doitPrendreLesValeursParDefautQuandRienNEstRegle() {
        // Act
        ProprietesFluxAvis proprietes = new ProprietesFluxAvis(null, 0, 0);

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesFluxAvis(Duration.ofSeconds(25), 5, 1_000));
    }

    @Test
    void doitPrendreLeBattementParDefautQuandIlEstNegatif() {
        // Act
        ProprietesFluxAvis proprietes = new ProprietesFluxAvis(Duration.ofSeconds(-1), 2, 3);

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesFluxAvis(ProprietesFluxAvis.BATTEMENT, 2, 3));
    }

    @Test
    void doitPrendreLeBattementParDefautQuandIlEstNul() {
        // Act
        ProprietesFluxAvis proprietes = new ProprietesFluxAvis(Duration.ZERO, 2, 3);

        // Assert
        assertThat(proprietes.battement()).isEqualTo(ProprietesFluxAvis.BATTEMENT);
    }

    @Test
    void doitGarderLesValeursReglees() {
        // Act
        ProprietesFluxAvis proprietes = new ProprietesFluxAvis(Duration.ofSeconds(10), 2, 3);

        // Assert
        assertThat(proprietes).extracting(ProprietesFluxAvis::battement, ProprietesFluxAvis::parPersonne, ProprietesFluxAvis::parInstance)
                .containsExactly(Duration.ofSeconds(10), 2, 3);
    }

    @Test
    void doitPlanifierLeBattementALaCadenceReglee() {
        // Arrange
        ProprietesFluxAvis proprietes = new ProprietesFluxAvis(Duration.ofSeconds(10), 2, 3);
        FluxAvisNonLusAdaptateur flux = configuration.fluxAvisNonLus(sources(), new DiffusionEntreInstancesMemoire(), proprietes);
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.battementFluxAvisNonLus(flux, proprietes).configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofSeconds(10)));
    }

    @Test
    void doitInscrireLesFluxALaDiffusionDesSignaux() {
        // Arrange
        DiffusionEntreInstancesMemoire diffusion = new DiffusionEntreInstancesMemoire();
        FluxAvisNonLusAdaptateur flux = configuration.fluxAvisNonLus(sources(), diffusion, new ProprietesFluxAvis(null, 0, 0));
        configuration.ecouteFluxAvisNonLus(flux);
        RecepteurFluxMemoire recepteur = new RecepteurFluxMemoire();
        flux.ouvrir(new LocataireId(UUID.randomUUID()), "chef", Instant.parse("2026-12-22T15:15:00Z"), recepteur);

        // Act
        diffusion.retablir();

        // Assert
        assertThat(recepteur.nombres).containsExactly(0L, 0L);
    }

    private static RegistreLocataires registre() {
        return new RegistreLocataires() {
            @Override
            public boolean estActif(LocataireId locataire) {
                return true;
            }

            @Override
            public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
                return false;
            }
        };
    }

    private FluxAvisNonLusAdaptateur.Sources sources() {
        return configuration.sourcesFluxAvisNonLus(new AvisAlertesMemoire(), registre(),
                new HorlogeReglable(Instant.parse("2026-12-22T15:00:00Z")));
    }
}
