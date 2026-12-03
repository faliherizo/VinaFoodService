package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class AuthentificationCouranteTest {

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doitRefuserDeLireUnJetonHorsDUneRequeteAuthentifiee() {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(AuthentificationCourante::jeton);
    }
}
