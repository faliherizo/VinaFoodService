package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;
import java.util.function.Supplier;

/**
 * Violation d'unicité, quelle que soit la couche qui l'enveloppe (ADR 0009) : {@link DuplicateKeyException} de Spring JDBC,
 * ou {@link SQLException} d'état {@value #UNICITE} (PostgreSQL) sous l'exception d'Hibernate.
 */
public final class ViolationUnicite {

    static final String UNICITE = "23505";

    private ViolationUnicite() {
    }

    public static boolean estEnCause(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof DuplicateKeyException
                    || cause instanceof SQLException sql && UNICITE.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    /** L'exception métier si l'erreur est une violation d'unicité, sinon l'erreur d'origine, intacte. */
    public static RuntimeException traduire(RuntimeException erreur, Supplier<? extends RuntimeException> metier) {
        return estEnCause(erreur) ? metier.get() : erreur;
    }
}
