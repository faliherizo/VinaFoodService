package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FluxAvisNonLus;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.SuivreAvisNonLusRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.SuivreAvisNonLusGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.RecepteurFluxMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Ouverture du flux de mes avis non lus (VF-77, ADR 0194) : le destinataire est le sujet de la session ; la fin est l'expiration du
 * jeton, bornée à 15 minutes ; un refus du port (limite atteinte) est rendu tel quel.
 */
class FluxAvisNonLusPilotageTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-22T15:00:00Z");
    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());

    private record Ouverture(LocataireId locataire, String destinataire, Instant fin) {
    }

    private final List<Ouverture> ouvertures = new ArrayList<>();
    private final FluxAvisNonLus.Abonnement abonnement = new FluxAvisNonLus.Abonnement() {
        @Override
        public Instant fin() {
            return MAINTENANT;
        }

        @Override
        public void fermer() {
            // Rien à libérer.
        }
    };
    private final SuivreAvisNonLusGestionnaire suivi = new SuivreAvisNonLusGestionnaire((locataire, destinataire, fin, recepteur) -> {
        ouvertures.add(new Ouverture(locataire, destinataire, fin));
        return destinataire.equals("sature") ? Optional.empty() : Optional.of(abonnement);
    }, new HorlogeReglable(MAINTENANT));

    @Test
    void doitSuivreLesAvisDuSujetDeLaSessionDansSonTenant() {
        // Act
        suivi.traiter(new SuivreAvisNonLusRequete(TENANT, new Acteur("chef"), Optional.empty()), new RecepteurFluxMemoire());

        // Assert
        assertThat(ouvertures).extracting(Ouverture::locataire, Ouverture::destinataire).containsExactly(tuple(TENANT, "chef"));
    }

    @Test
    void doitFinirALExpirationDuJetonQuandElleVientAvantQuinzeMinutes() {
        // Arrange
        Instant expiration = MAINTENANT.plus(Duration.ofMinutes(5));

        // Act
        suivi.traiter(new SuivreAvisNonLusRequete(TENANT, new Acteur("chef"), Optional.of(expiration)), new RecepteurFluxMemoire());

        // Assert
        assertThat(ouvertures).extracting(Ouverture::fin).containsExactly(expiration);
    }

    @Test
    void doitFinirAuPlusTardQuinzeMinutesApresLOuverture() {
        // Arrange
        Instant expiration = MAINTENANT.plus(Duration.ofHours(8));

        // Act
        suivi.traiter(new SuivreAvisNonLusRequete(TENANT, new Acteur("chef"), Optional.of(expiration)), new RecepteurFluxMemoire());

        // Assert
        assertThat(ouvertures).extracting(Ouverture::fin).containsExactly(MAINTENANT.plus(Duration.ofMinutes(15)));
    }

    @Test
    void doitFinirQuinzeMinutesApresLOuvertureSansExpirationConnue() {
        // Act
        suivi.traiter(new SuivreAvisNonLusRequete(TENANT, new Acteur("chef"), Optional.empty()), new RecepteurFluxMemoire());

        // Assert
        assertThat(ouvertures).extracting(Ouverture::fin).containsExactly(MAINTENANT.plus(SuivreAvisNonLusGestionnaire.DUREE_MAXIMALE));
    }

    @Test
    void doitFinirAuPlafondQuandLeJetonExpireExactementAQuinzeMinutes() {
        // Arrange
        Instant expiration = MAINTENANT.plus(Duration.ofMinutes(15));

        // Act
        suivi.traiter(new SuivreAvisNonLusRequete(TENANT, new Acteur("chef"), Optional.of(expiration)), new RecepteurFluxMemoire());

        // Assert
        assertThat(ouvertures).extracting(Ouverture::fin).containsExactly(expiration);
    }

    @Test
    void doitRendreLAbonnementOuvert() {
        // Act
        Optional<FluxAvisNonLus.Abonnement> ouvert = suivi.traiter(new SuivreAvisNonLusRequete(TENANT, new Acteur("chef"),
                Optional.empty()), new RecepteurFluxMemoire());

        // Assert
        assertThat(ouvert).containsSame(abonnement);
    }

    @Test
    void doitRendreVideQuandLaLimiteEstAtteinte() {
        // Act
        Optional<FluxAvisNonLus.Abonnement> refuse = suivi.traiter(new SuivreAvisNonLusRequete(TENANT, new Acteur("sature"),
                Optional.empty()), new RecepteurFluxMemoire());

        // Assert
        assertThat(refuse).isEmpty();
    }

    @Test
    void doitExigerUneExpirationExplicite() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new SuivreAvisNonLusRequete(TENANT, new Acteur("chef"), null));
    }
}
