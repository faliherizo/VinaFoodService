package ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Règle 11 : une écriture refusée par la base ne recopie pas les valeurs saisies au journal. */
@ExtendWith(OutputCaptureExtension.class)
class JournalSqlTest extends IntegrationPostgres {

    @Autowired
    private RegionRepository regions;

    @Test
    void doitTaireLesValeursDUneEcritureRefusee(CapturedOutput journal) {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        regions.ajouter(OrganisationFabrique.region(locataire, "VALEUR-SAISIE"));

        // Act
        Throwable refus = catchThrowable(() -> regions.ajouter(OrganisationFabrique.region(locataire, "VALEUR-SAISIE")));

        // Assert
        assertThat(refus).isInstanceOf(CodeDejaUtilise.class);
        assertThat(journal.getAll()).doesNotContain("VALEUR-SAISIE");
    }
}
