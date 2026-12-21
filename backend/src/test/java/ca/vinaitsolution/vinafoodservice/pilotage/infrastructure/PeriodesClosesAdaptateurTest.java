package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ParametresAnomaliesRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.inventaire.adaptateur.PeriodesClosesAdaptateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Clôture servie à l'inventaire (VF-64) : mois civil et délai du tenant, 5 jours par défaut ; aucune si le contrôle est désactivé. */
class PeriodesClosesAdaptateurTest {

    private static final LocalDate TRENTE_NOVEMBRE = LocalDate.of(2026, 11, 30);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ParametresAnomaliesRepositoryMemoire parametres = new ParametresAnomaliesRepositoryMemoire();
    private final PeriodesClosesAdaptateur periodes = new PeriodesClosesAdaptateur(parametres);

    @ParameterizedTest(name = "novembre est clos le {0} : {1}")
    @CsvSource({"2026-11-30, false", "2026-12-05, false", "2026-12-06, true"})
    void doitCloreLeMoisAuTermeDuDelaiParDefaut(LocalDate aujourdhui, boolean estClose) {
        // Act
        boolean resultat = periodes.estClose(locataire, TRENTE_NOVEMBRE, aujourdhui);

        // Assert
        assertThat(resultat).isEqualTo(estClose);
    }

    @Test
    void doitSuivreLeDelaiRegleParLeTenant() {
        // Arrange
        regler(true, 20);

        // Act
        boolean avantTerme = periodes.estClose(locataire, TRENTE_NOVEMBRE, LocalDate.of(2026, 12, 20));

        // Assert
        assertThat(avantTerme).isFalse();
        assertThat(periodes.estClose(locataire, TRENTE_NOVEMBRE, LocalDate.of(2026, 12, 21))).isTrue();
    }

    @Test
    void doitNeCloreAucunePeriodeQuandLeTenantDesactiveLeControle() {
        // Arrange
        regler(false, 0);

        // Act
        boolean estClose = periodes.estClose(locataire, LocalDate.of(2020, 1, 1), LocalDate.of(2026, 12, 21));

        // Assert
        assertThat(estClose).isFalse();
    }

    private void regler(boolean estActif, int delai) {
        parametres.enregistrer(new ParametresAnomalies(locataire, Map.of(TypeAnomalie.MODIFICATION_APRES_CLOTURE,
                new ReglageAnomalie(TypeAnomalie.MODIFICATION_APRES_CLOTURE, estActif, delai, 0)),
                new Revision(VersionAgregat.INITIALE.suivante(), Optional.empty(), Instant.EPOCH)), VersionAgregat.INITIALE);
    }
}
