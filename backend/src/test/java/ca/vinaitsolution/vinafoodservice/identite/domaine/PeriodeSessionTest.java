package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Durée absolue d'une session (ASVS V3.3.2, VM-02b) : échéance au plus tôt de l'inactivité et de la durée absolue la plus stricte. */
class PeriodeSessionTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-27T15:00:00Z");
    private static final Duration PLATEFORME = Duration.ofHours(8);

    @Test
    void doitExpirerParInactiviteLoinDeLaDureeAbsolue() {
        // Arrange
        PeriodeSession periode = new PeriodeSession(Duration.ofMinutes(30), MAINTENANT, Optional.empty());

        // Act
        Instant echeance = periode.echeance(MAINTENANT, PLATEFORME);

        // Assert
        assertThat(echeance).isEqualTo(MAINTENANT.plus(Duration.ofMinutes(30)));
    }

    @Test
    void doitExpirerALaDureeAbsolueDeLaPlateformeDepuisLAuthentification() {
        // Arrange
        PeriodeSession periode = new PeriodeSession(Duration.ofMinutes(30), MAINTENANT.minus(Duration.ofHours(8)).plusSeconds(60),
                Optional.empty());

        // Act
        Instant echeance = periode.echeance(MAINTENANT, PLATEFORME);

        // Assert
        assertThat(echeance).isEqualTo(MAINTENANT.plusSeconds(60));
    }

    @Test
    void doitPreferLaDureeDuTenantSeulementSiElleEstPlusStricte() {
        // Arrange
        PeriodeSession stricte = new PeriodeSession(Duration.ofMinutes(30), MAINTENANT, Optional.of(new DureeAbsolueSession(60)));
        PeriodeSession laxiste = new PeriodeSession(Duration.ofMinutes(30), MAINTENANT, Optional.of(new DureeAbsolueSession(1440)));

        // Act
        Duration appliquee = stricte.absolue(PLATEFORME);

        // Assert
        assertThat(appliquee).isEqualTo(Duration.ofHours(1));
        assertThat(laxiste.absolue(PLATEFORME)).isEqualTo(PLATEFORME);
    }

    @Test
    void doitSavoirSiLaDureeDuTenantEstAtteinte() {
        // Arrange
        PeriodeSession periode = new PeriodeSession(Duration.ofMinutes(30), MAINTENANT, Optional.of(new DureeAbsolueSession(60)));

        // Act
        boolean atteinte = periode.depasseLaDureeDuTenant(MAINTENANT.plus(Duration.ofMinutes(60)));

        // Assert
        assertThat(atteinte).isTrue();
        assertThat(periode.depasseLaDureeDuTenant(MAINTENANT.plus(Duration.ofMinutes(59)))).isFalse();
        assertThat(new PeriodeSession(Duration.ofMinutes(30), MAINTENANT, Optional.empty())
                .depasseLaDureeDuTenant(MAINTENANT.plus(Duration.ofDays(2)))).isFalse();
    }

    @Test
    void doitDonnerLaPeriodeDesParametresDuTenant() {
        // Arrange
        ParametresSession parametres = new ParametresSession(new LocataireId(UUID.randomUUID()), new DelaiInactivite(45),
                Optional.of(new DureeAbsolueSession(120)));

        // Act
        PeriodeSession periode = parametres.periode(MAINTENANT);

        // Assert
        assertThat(periode).isEqualTo(new PeriodeSession(Duration.ofMinutes(45), MAINTENANT, Optional.of(new DureeAbsolueSession(120))));
        assertThat(new DureeAbsolueSession(120).duree()).isEqualTo(Duration.ofHours(2));
    }

    @ParameterizedTest
    @ValueSource(ints = {59, 1441})
    void doitRefuserUneDureeAbsolueHorsBornes(int minutes) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DureeAbsolueSession(minutes));
    }

    @Test
    void doitExigerLaDureeAbsolueFacultativeDesParametres() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ParametresSession(locataire, DelaiInactivite.DEFAUT, null));
    }
}
