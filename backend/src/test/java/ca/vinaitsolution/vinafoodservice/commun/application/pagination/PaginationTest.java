package ca.vinaitsolution.vinafoodservice.commun.application.pagination;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaginationTest {

    @Test
    void doitCalculerLeDecalageDeLaPage() {
        // Arrange
        Pagination pagination = new Pagination(3, 20);

        // Act
        int decalage = pagination.decalage();

        // Assert
        assertThat(decalage).isEqualTo(40);
    }

    @Test
    void doitRefuserUnePageInferieureAUn() {
        // Act & Assert
        assertThatThrownBy(() -> new Pagination(0, 20)).isInstanceOf(ValidationEchouee.class)
                .extracting(exception -> ((ValidationEchouee) exception).erreurs())
                .asList().containsExactly(new ErreurChamp("page", Pagination.PAGE_INVALIDE));
    }

    @ParameterizedTest
    @CsvSource({"0", "101"})
    void doitRefuserUneTailleHorsBornes(int taille) {
        // Act & Assert
        assertThatThrownBy(() -> new Pagination(1, taille)).isInstanceOf(ValidationEchouee.class)
                .extracting(exception -> ((ValidationEchouee) exception).erreurs())
                .asList().containsExactly(new ErreurChamp("taille", Pagination.TAILLE_INVALIDE));
    }
}
