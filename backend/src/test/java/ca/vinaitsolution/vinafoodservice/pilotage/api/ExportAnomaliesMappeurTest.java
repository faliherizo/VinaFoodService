package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ExportAnomaliesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur.PilotageMappeur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterAnomaliesRequete;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Demande d'export CSV des anomalies (VF-83) : les filtres de l'écran et la langue des en-têtes. */
class ExportAnomaliesMappeurTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.fromString("00000000-0000-0000-0000-000000000083"));

    @Test
    void doitTransmettreLesFiltresSaisisEtLaLangueAnglaise() {
        // Arrange
        UUID site = UUID.randomUUID();
        ExportAnomaliesDemande demande = new ExportAnomaliesDemande(site, "CORRECTIONS_REPETEES", "A_EXAMINER", LocalDate.of(2026, 12, 1));

        // Act
        ExporterAnomaliesRequete requete = PilotageMappeur.exportAnomalies(LOCATAIRE, demande, Locale.CANADA);

        // Assert
        assertThat(requete).isEqualTo(new ExporterAnomaliesRequete(LOCATAIRE, new AnomaliesRequete.Filtres(Optional.of(site),
                Optional.of("CORRECTIONS_REPETEES"), Optional.of("A_EXAMINER"), Optional.of(LocalDate.of(2026, 12, 1))), "en-CA"));
    }

    @Test
    void doitTraiterLesFiltresAbsentsCommeTousEtLeFrancaisParDefaut() {
        // Arrange
        ExportAnomaliesDemande demande = new ExportAnomaliesDemande(null, null, null, null);

        // Act
        ExporterAnomaliesRequete requete = PilotageMappeur.exportAnomalies(LOCATAIRE, demande, Locale.CANADA_FRENCH);

        // Assert
        assertThat(requete).isEqualTo(new ExporterAnomaliesRequete(LOCATAIRE, new AnomaliesRequete.Filtres(Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty()), "fr-CA"));
    }
}
