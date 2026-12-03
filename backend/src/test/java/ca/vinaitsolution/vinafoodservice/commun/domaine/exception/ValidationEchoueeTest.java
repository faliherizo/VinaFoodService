package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ValidationEchoueeTest {

    @Test
    void doitPorterLeCodeCommunEtLErreurDuChamp() {
        // Act
        ValidationEchouee exception = ValidationEchouee.surLeChamp("nom", "patient.nom.invalide");

        // Assert
        assertThat(exception.code()).isEqualTo(ValidationEchouee.CODE);
        assertThat(exception.erreurs()).containsExactly(new ErreurChamp("nom", "patient.nom.invalide"));
    }

    @Test
    void doitRefuserUneValidationSansErreur() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ValidationEchouee(List.of()));
    }
}
