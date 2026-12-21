package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/** ADR 0009 : la violation d'unicité est retrouvée même enveloppée par Spring Data JPA / Hibernate, et rien d'autre n'est traduit. */
class ViolationUniciteTest {

    @Test
    void doitTraduireUneViolationEnveloppee() {
        // Arrange
        RuntimeException enveloppee = new IllegalStateException("action", new DuplicateKeyException("unicité"));

        // Act
        RuntimeException traduite = ViolationUnicite.traduire(enveloppee, () -> new IllegalArgumentException("métier"));

        // Assert
        assertThat(traduite).isInstanceOf(IllegalArgumentException.class).hasMessage("métier");
    }

    @Test
    void doitReconnaitreLEtatSqlDUniciteSousHibernate() {
        // Arrange
        RuntimeException hibernate = new IllegalStateException("flush", new SQLException("doublon", "23505"));

        // Act
        boolean unicite = ViolationUnicite.estEnCause(hibernate);

        // Assert
        assertThat(unicite).isTrue();
    }

    /** L'état SQL varie d'un SGBD à l'autre ; la nature de la contrainte est lue par Hibernate (ADR 0189). */
    @ParameterizedTest
    @CsvSource({"UNIQUE, true", "FOREIGN_KEY, false"})
    void doitReconnaitreLaContrainteDUniciteDUnAutreSgbd(ConstraintKind nature, boolean attendue) {
        // Arrange
        RuntimeException sqlServer = new IllegalStateException("flush",
                new ConstraintViolationException("contrainte", new SQLException("doublon", "23000", 2627), nature, "region_code_uk"));

        // Act
        boolean unicite = ViolationUnicite.estEnCause(sqlServer);

        // Assert
        assertThat(unicite).isEqualTo(attendue);
    }

    @Test
    void doitIgnorerUnAutreEtatSql() {
        // Arrange
        RuntimeException contrainte = new IllegalStateException("flush", new SQLException("clé étrangère", "23503"));

        // Act
        boolean unicite = ViolationUnicite.estEnCause(contrainte);

        // Assert
        assertThat(unicite).isFalse();
    }

    @Test
    void doitLaisserIntacteUneAutreErreur() {
        // Arrange
        RuntimeException autre = new IllegalStateException("panne", new RuntimeException("cause"));

        // Act
        RuntimeException traduite = ViolationUnicite.traduire(autre, () -> new IllegalArgumentException("métier"));

        // Assert
        assertThat(traduite).isSameAs(autre);
    }
}
