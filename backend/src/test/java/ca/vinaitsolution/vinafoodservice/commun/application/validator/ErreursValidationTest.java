package ca.vinaitsolution.vinafoodservice.commun.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErreursValidationTest {

    @Test
    void doitRendreLaValeurConstruiteQuandElleEstValide() {
        // Arrange
        ErreursValidation erreurs = new ErreursValidation();

        // Act
        Optional<String> valeur = erreurs.champ(() -> "ok");

        // Assert
        assertThat(valeur).contains("ok");
    }

    @Test
    void doitRapporterToutesLesErreursCollecteesEnUneFois() {
        // Arrange
        ErreursValidation erreurs = new ErreursValidation();
        erreurs.champ(() -> {
            throw ValidationEchouee.surLeChamp("nom", "invalide");
        });
        erreurs.ajouter("prenom", "requis");

        // Act & Assert
        assertThatThrownBy(erreurs::verifier).isInstanceOf(ValidationEchouee.class)
                .extracting(exception -> ((ValidationEchouee) exception).erreurs()).asList()
                .containsExactly(new ErreurChamp("nom", "invalide"), new ErreurChamp("prenom", "requis"));
    }

    @Test
    void doitAccepterUneDemandeSansErreur() {
        // Arrange
        ErreursValidation erreurs = new ErreursValidation();

        // Act
        Throwable refus = catchThrowable(erreurs::verifier);

        // Assert
        assertThat(refus).isNull();
    }
}
