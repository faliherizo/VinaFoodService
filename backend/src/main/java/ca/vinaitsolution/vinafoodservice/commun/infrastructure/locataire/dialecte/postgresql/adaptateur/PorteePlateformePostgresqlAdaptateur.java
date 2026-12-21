package ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** RLS forcée de PostgreSQL : {@code app.portee = 'plateforme'}, lue par la seule politique du registre et du schéma plateforme. */
@DialectePostgresql
public class PorteePlateformePostgresqlAdaptateur implements PorteePlateforme {

    private final JdbcClient jdbc;

    public PorteePlateformePostgresqlAdaptateur(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void appliquer() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("La portée plateforme exige une transaction");
        }
        jdbc.sql("SELECT set_config('app.portee', 'plateforme', true)").query().singleRow();
    }
}
