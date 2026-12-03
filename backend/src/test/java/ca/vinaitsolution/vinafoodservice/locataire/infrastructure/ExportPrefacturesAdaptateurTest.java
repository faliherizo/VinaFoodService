package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.export.adaptateur.PrefacturesCsvAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.export.adaptateur.PrefacturesXlsxAdaptateur;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Écriture des exports de préfactures : une erreur d'entrée-sortie n'est jamais avalée. */
class ExportPrefacturesAdaptateurTest {

    @Test
    void doitPropagerUneErreurDEcritureDuClasseur() {
        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> PrefacturesXlsxAdaptateur.octets(sortie -> {
            throw new IOException("disque plein");
        }));
    }

    @Test
    void doitNeutraliserUneFormuleDansUneCelluleCsv() {
        // Act
        String cellule = PrefacturesCsvAdaptateur.cellule("=SOMME(A1)");

        // Assert
        assertThat(cellule).isEqualTo("\"'=SOMME(A1)\"");
    }

    @Test
    void doitNeutraliserUneTabulationOuUnRetourEnTete() {
        // Act
        String tabulation = PrefacturesCsvAdaptateur.cellule("\t=1+1");

        // Assert
        assertThat(tabulation).isEqualTo("\"'\t=1+1\"");
        assertThat(PrefacturesCsvAdaptateur.cellule("\r=1+1")).isEqualTo("\"'\r=1+1\"");
    }
}
