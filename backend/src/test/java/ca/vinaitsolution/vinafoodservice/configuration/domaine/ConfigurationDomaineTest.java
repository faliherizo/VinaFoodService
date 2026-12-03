package ca.vinaitsolution.vinafoodservice.configuration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.PermissionConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Tableau de bord du tenant (MT-06 a, règles 3 et 4) : composition bornée sans doublon, visibilité selon les permissions. */
class ConfigurationDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    @Test
    void doitNeMontrerQueLesIndicateursPermisDansLOrdreChoisi() {
        // Arrange
        TableauDeBord tableau = new TableauDeBord(LOCATAIRE, List.of(IndicateurTableau.EXCEPTIONS, IndicateurTableau.ECLOSIONS_OUVERTES,
                IndicateurTableau.CAS_SUIVIS));

        // Act
        List<IndicateurTableau> visibles = tableau.visibles(Set.of("surveillance.lire", "integration.lire"));

        // Assert
        assertThat(visibles).containsExactly(IndicateurTableau.EXCEPTIONS, IndicateurTableau.CAS_SUIVIS);
    }

    @Test
    void doitProposerTousLesIndicateursDuCodeParDefaut() {
        // Act
        TableauDeBord tableau = TableauDeBord.parDefaut(LOCATAIRE);

        // Assert
        assertThat(tableau.indicateurs()).containsExactly(IndicateurTableau.values());
        assertThat(IndicateurTableau.parNom("SIGNAUX")).contains(IndicateurTableau.SIGNAUX);
        assertThat(IndicateurTableau.parNom("signaux")).isEmpty();
        assertThat(PermissionConfiguration.ADMINISTRER.code()).isEqualTo("configuration.administrer");
    }

    @Test
    void doitRefuserUnTableauVide() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new TableauDeBord(LOCATAIRE, List.of()));
    }

    @Test
    void doitRefuserUnDoublon() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new TableauDeBord(LOCATAIRE, List.of(IndicateurTableau.SIGNAUX,
                IndicateurTableau.SIGNAUX)));
    }

    @Test
    void doitJugerInvalidesPlusDeDouzeIndicateurs() {
        // Act
        boolean valide = TableauDeBord.estValide(Collections.nCopies(TableauDeBord.MAXIMUM + 1, IndicateurTableau.SIGNAUX));

        // Assert
        assertThat(valide).isFalse();
    }

    @Test
    void doitExigerLeTenant() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new TableauDeBord(null, List.of(IndicateurTableau.SIGNAUX)));
    }
}
