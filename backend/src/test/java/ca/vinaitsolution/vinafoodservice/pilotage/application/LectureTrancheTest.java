package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LectureTranche;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Tranche;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Jours d'une tranche lus jusqu'au jour de référence de la période entière (VF-98, ADR 0207). */
class LectureTrancheTest {

    private static final LocalDate SEIZE_OCTOBRE = LocalDate.of(2026, 10, 16);
    private static final LocalDate FIN_OCTOBRE = LocalDate.of(2026, 10, 31);

    private final Tranche apres = Tranche.entiere(new Periode(SEIZE_OCTOBRE, FIN_OCTOBRE), Set.of(UUID.randomUUID()));

    @Test
    void doitNeLireAucunJourQuandLaTrancheCommenceApresLaReference() {
        // Arrange
        LectureTranche lecture = new LectureTranche(apres, LocalDate.of(2026, 10, 10), false);

        // Act
        Optional<Periode> jours = lecture.joursJusquALaReference();

        // Assert
        assertThat(jours).isEmpty();
    }

    @Test
    void doitBornerLesJoursAuJourDeReferenceDansLaTranche() {
        // Arrange
        LectureTranche lecture = new LectureTranche(apres, SEIZE_OCTOBRE.plusDays(2), true);

        // Act
        Optional<Periode> jours = lecture.joursJusquALaReference();

        // Assert
        assertThat(jours).contains(new Periode(SEIZE_OCTOBRE, SEIZE_OCTOBRE.plusDays(2)));
    }

    @Test
    void doitLireTouteLaTrancheQuandLaReferenceLaSuit() {
        // Arrange
        LectureTranche lecture = new LectureTranche(apres, LocalDate.of(2026, 11, 10), true);

        // Act
        Optional<Periode> jours = lecture.joursJusquALaReference();

        // Assert
        assertThat(jours).contains(apres.periode());
    }
}
