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
        TableauDeBord tableau = new TableauDeBord(LOCATAIRE, List.of(IndicateurTableau.COMMANDES_A_VALIDER, IndicateurTableau.PRESENCES_PREVUES,
                IndicateurTableau.VALEUR_INVENTAIRE));

        // Act
        List<IndicateurTableau> visibles = tableau.visibles(Set.of("inventaire.lire", "approvisionnement.lire"));

        // Assert
        assertThat(visibles).containsExactly(IndicateurTableau.COMMANDES_A_VALIDER, IndicateurTableau.VALEUR_INVENTAIRE);
    }

    @Test
    void doitProposerLesIndicateursParDefautDuCode() {
        // Act
        TableauDeBord tableau = TableauDeBord.parDefaut(LOCATAIRE);

        // Assert
        assertThat(tableau.indicateurs()).containsExactlyElementsOf(IndicateurTableau.parDefaut()).endsWith(IndicateurTableau.ALERTES);
        assertThat(IndicateurTableau.parNom("CYCLES_EN_VALIDATION")).contains(IndicateurTableau.CYCLES_EN_VALIDATION);
        assertThat(IndicateurTableau.parNom("cycles_en_validation")).isEmpty();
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
        assertThatIllegalArgumentException().isThrownBy(() -> new TableauDeBord(LOCATAIRE, List.of(IndicateurTableau.CYCLES_EN_VALIDATION,
                IndicateurTableau.CYCLES_EN_VALIDATION)));
    }

    @Test
    void doitJugerInvalidesPlusDeDouzeIndicateurs() {
        // Act
        boolean valide = TableauDeBord.estValide(Collections.nCopies(TableauDeBord.MAXIMUM + 1, IndicateurTableau.CYCLES_EN_VALIDATION));

        // Assert
        assertThat(valide).isFalse();
    }

    @Test
    void doitExigerLeTenant() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new TableauDeBord(null, List.of(IndicateurTableau.CYCLES_EN_VALIDATION)));
    }
}
