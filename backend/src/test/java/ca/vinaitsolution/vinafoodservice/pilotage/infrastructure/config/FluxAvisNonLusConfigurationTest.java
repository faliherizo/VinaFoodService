package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion.DiffusionEntreInstancesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.AvisAlertesMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.RecepteurFluxMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.proprietes.ProprietesFluxAvis;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.Recepteurs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** Réglages du flux du compteur (VF-77, ADR 0194) : valeurs par défaut, battement sur son propre fil, qui survit à un échec. */
class FluxAvisNonLusConfigurationTest {

    private final ConfigurationFluxAvisNonLus configuration = new ConfigurationFluxAvisNonLus();
    private final List<AutoCloseable> fils = new ArrayList<>();

    @AfterEach
    void arreterLesBattements() {
        fils.forEach(FluxAvisNonLusConfigurationTest::arreter);
    }

    private static void arreter(AutoCloseable fil) {
        try {
            fil.close();
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }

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
    void doitBattreSurSonPropreFilALaCadenceReglee() {
        // Arrange
        ProprietesFluxAvis proprietes = new ProprietesFluxAvis(Duration.ofMillis(50), 2, 3);
        FluxAvisNonLusAdaptateur flux = configuration.fluxAvisNonLus(sources(registre()), new DiffusionEntreInstancesMemoire(), proprietes);
        RecepteurFluxMemoire recepteur = new RecepteurFluxMemoire();
        flux.ouvrir(new LocataireId(UUID.randomUUID()), "chef", Instant.parse("2026-12-22T15:15:00Z"), recepteur);

        // Act
        fils.add(configuration.battementFluxAvisNonLus(flux, proprietes));

        // Assert
        assertThat(Recepteurs.attendre(() -> recepteur.battements.get() >= 2)).isTrue();
    }

    @Test
    void doitContinuerDeBattreApresUnBattementEnEchec() {
        // Arrange
        AtomicInteger releves = new AtomicInteger();
        ProprietesFluxAvis proprietes = new ProprietesFluxAvis(Duration.ofMillis(50), 2, 3);
        FluxAvisNonLusAdaptateur flux = configuration.fluxAvisNonLus(sources(registreEnPanne(releves)), new DiffusionEntreInstancesMemoire(),
                proprietes);
        flux.ouvrir(new LocataireId(UUID.randomUUID()), "chef", Instant.parse("2026-12-22T15:15:00Z"), new RecepteurFluxMemoire());

        // Act
        fils.add(configuration.battementFluxAvisNonLus(flux, proprietes));

        // Assert
        assertThat(Recepteurs.attendre(() -> releves.get() >= 2)).isTrue();
    }

    @Test
    void doitInscrireLesFluxALaDiffusionDesSignaux() {
        // Arrange
        DiffusionEntreInstancesMemoire diffusion = new DiffusionEntreInstancesMemoire();
        FluxAvisNonLusAdaptateur flux = configuration.fluxAvisNonLus(sources(registre()), diffusion, new ProprietesFluxAvis(null, 0, 0));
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

    /** Registre dont chaque relevé échoue, et qui compte ses relevés. */
    private static RegistreLocataires registreEnPanne(AtomicInteger releves) {
        return new RegistreLocataires() {
            @Override
            public boolean estActif(LocataireId locataire) {
                releves.incrementAndGet();
                throw new IllegalStateException("registre d'essai en panne");
            }

            @Override
            public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
                return false;
            }
        };
    }

    private FluxAvisNonLusAdaptateur.Sources sources(RegistreLocataires registre) {
        return configuration.sourcesFluxAvisNonLus(new AvisAlertesMemoire(), registre,
                new HorlogeReglable(Instant.parse("2026-12-22T15:00:00Z")));
    }
}
