package ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * RLS forcée de PostgreSQL : le tenant est posé dans {@code app.locataire_id}, que la politique de chaque table compare à
 * {@code locataire_id}, pour la durée de la transaction ({@code set_config(..., true)}).
 */
@DialectePostgresql
public class PorteeLocatairePostgresqlAdaptateur implements PorteeLocataire {

    private final JdbcClient jdbc;

    public PorteeLocatairePostgresqlAdaptateur(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void appliquer(LocataireId locataire) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("La portée du tenant exige une transaction");
        }
        jdbc.sql("SELECT set_config('app.locataire_id', :locataire, true)")
                .param("locataire", locataire.valeur().toString())
                .query().singleRow();
    }
}
