package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.TypesIdentifiantFabrique;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TypeIdentifiantTest {

    @Test
    void doitCreerInactifUnTypeDeSensibiliteElevee() {
        // Act
        TypeIdentifiant nas = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.nas());

        // Assert
        assertThat(nas.activation().estActif()).isFalse();
    }

    @Test
    void doitCreerActifUnTypeDeSensibiliteModeree() {
        // Act
        TypeIdentifiant nam = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.nam());

        // Assert
        assertThat(nam.activation().estActif()).isTrue();
    }

    @Test
    void doitRefuserDActiverUnTypeSensibleSansJustification() {
        // Arrange
        TypeIdentifiant nas = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.nas());

        // Act & Assert
        assertThatThrownBy(() -> nas.activer(Optional.empty())).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("justification", TypeIdentifiant.JUSTIFICATION_REQUISE));
    }

    @Test
    void doitActiverUnTypeSensibleAvecSaJustification() {
        // Arrange
        TypeIdentifiant nas = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.nas());
        Justification justification = new Justification("Exigé par le programme provincial X");

        // Act
        nas.activer(Optional.of(justification));

        // Assert
        assertThat(nas.activation().estActif()).isTrue();
        assertThat(nas.activation().justification()).contains(justification);
    }

    @Test
    void doitActiverSansJustificationUnTypePeuSensible() {
        // Arrange
        TypeIdentifiant nam = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.nam());
        nam.desactiver();

        // Act
        nam.activer(Optional.empty());

        // Assert
        assertThat(nam.activation().estActif()).isTrue();
    }

    @Test
    void doitConserverLaJustificationALaDesactivation() {
        // Arrange
        TypeIdentifiant nas = TypesIdentifiantFabrique.type(TypesIdentifiantFabrique.nouveauLocataire(),
                TypesIdentifiantFabrique.nas());
        Justification justification = new Justification("Exigé par le programme provincial X");
        nas.activer(Optional.of(justification));

        // Act
        nas.desactiver();

        // Assert
        assertThat(nas.activation().estActif()).isFalse();
        assertThat(nas.activation().justification()).contains(justification);
    }
}
