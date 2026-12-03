package ca.vinaitsolution.vinafoodservice.portabilite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.entite.DemandeExport;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.ExportId;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.MotifExport;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.PermissionPortabilite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Motif et demande d'export (MT-09 a, règle 4, CA-3). */
class PortabiliteDomaineTest {

    @Test
    void doitRetirerLesEspacesDuMotif() {
        // Act
        MotifExport motif = new MotifExport("  Réversibilité demandée par la DSI  ");

        // Assert
        assertThat(motif.valeur()).isEqualTo("Réversibilité demandée par la DSI");
        assertThat(PermissionPortabilite.EXPORTER.code()).isEqualTo("portabilite.exporter");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abcd", "   abcd   ", "motif\navec saut"})
    void doitRefuserUnMotifTropCourtOuPorteurDeControle(String texte) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new MotifExport(texte));
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Act
        boolean valide = MotifExport.estValide("m".repeat(MotifExport.MAXIMUM + 1));

        // Assert
        assertThat(valide).isFalse();
    }

    @Test
    void doitRefuserUnMotifAbsent() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new MotifExport(null));
    }

    @Test
    void doitRefuserUneDemandeIncomplete() {
        // Arrange
        ExportId id = new ExportId(UUID.randomUUID());
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        MotifExport motif = new MotifExport("Fin de contrat");

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new DemandeExport(id, locataire, new Acteur("admin-1"), motif, null));
    }

    @Test
    void doitRefuserUnIdentifiantDExportAbsent() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ExportId(null));
    }

    @Test
    void doitConserverLaDemande() {
        // Act
        DemandeExport demande = new DemandeExport(new ExportId(UUID.randomUUID()), new LocataireId(UUID.randomUUID()), new Acteur("a"),
                new MotifExport("Fin de contrat"), Instant.EPOCH);

        // Assert
        assertThat(demande.demandeeLe()).isEqualTo(Instant.EPOCH);
    }
}
