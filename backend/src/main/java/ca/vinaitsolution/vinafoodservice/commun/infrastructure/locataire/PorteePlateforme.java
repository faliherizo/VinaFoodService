package ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Portée de la console plateforme (ADR 0011) : rend visible tout le registre des tenants, et lui seul (la politique RLS des
 * autres tables l'ignore). Portée transaction. Réservée au module {@code locataire} (règle ArchUnit).
 */
@Component
public class PorteePlateforme {

    private final JdbcClient jdbc;

    public PorteePlateforme(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void appliquer() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("La portée plateforme exige une transaction");
        }
        jdbc.sql("SELECT set_config('app.portee', 'plateforme', true)").query().singleRow();
    }
}
