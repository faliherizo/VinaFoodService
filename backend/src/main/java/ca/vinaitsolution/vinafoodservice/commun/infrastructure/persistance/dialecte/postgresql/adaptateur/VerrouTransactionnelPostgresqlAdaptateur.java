package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouIndisponible;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.SQLException;
import java.time.Duration;

/**
 * Verrou consultatif de transaction de PostgreSQL ({@code pg_advisory_xact_lock}) sur le hachage de la clé. Une collision de hachage
 * ne fait que sérialiser deux clés, sans risque. L'attente est bornée par {@code lock_timeout} le temps de la seule prise du verrou,
 * puis la valeur courante est rétablie ; elle se compte au moins en millisecondes, car PostgreSQL lit {@code lock_timeout = 0} comme
 * une attente illimitée.
 */
@DialectePostgresql
public class VerrouTransactionnelPostgresqlAdaptateur implements VerrouTransactionnel {

    private static final String ATTENTE_DEPASSEE = "55P03";

    private final JdbcClient jdbc;

    public VerrouTransactionnelPostgresqlAdaptateur(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void prendre(CleVerrou cle) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Un verrou transactionnel exige une transaction");
        }
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:cle, 0))").param("cle", cle.valeur()).query().singleRow();
    }

    @Override
    public void prendre(CleVerrou cle, Duration attente) {
        if (attente.toMillis() < 1) {
            throw new IllegalArgumentException("l'attente d'un verrou doit valoir au moins 1 ms");
        }
        String courant = jdbc.sql("SELECT current_setting('lock_timeout')").query(String.class).single();
        regler(attente.toMillis() + "ms");
        try {
            prendre(cle);
        } catch (DataAccessException refus) {
            throw estAttenteDepassee(refus) ? new VerrouIndisponible(cle, refus) : refus;
        }
        regler(courant);
    }

    /** SQLSTATE 55P03 ({@code lock_not_available}) : PostgreSQL l'émet quand {@code lock_timeout} est atteint. */
    private static boolean estAttenteDepassee(DataAccessException refus) {
        return refus.getMostSpecificCause() instanceof SQLException cause && ATTENTE_DEPASSEE.equals(cause.getSQLState());
    }

    private void regler(String delai) {
        jdbc.sql("SELECT set_config('lock_timeout', :delai, true)").param("delai", delai).query().singleRow();
    }
}
