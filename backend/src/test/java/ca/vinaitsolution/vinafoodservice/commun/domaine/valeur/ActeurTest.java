package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ActeurTest {

    @Test
    void doitRefuserUnSujetVide() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Acteur(" "));
    }
}
