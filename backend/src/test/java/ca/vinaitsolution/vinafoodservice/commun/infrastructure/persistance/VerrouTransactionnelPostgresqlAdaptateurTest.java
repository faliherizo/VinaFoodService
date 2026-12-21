package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Verrou consultatif de PostgreSQL (ADR 0189) : contrat du port, puis l'attente bornée limitée à la prise du verrou. */
class VerrouTransactionnelPostgresqlAdaptateurTest extends IntegrationPostgres implements VerrouTransactionnelContrat {

    @Autowired
    private VerrouTransactionnel verrou;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcClient jdbc;

    @Override
    public VerrouTransactionnel verrou() {
        return verrou;
    }

    @Override
    public TransactionTemplate transaction() {
        return transaction;
    }

    @Test
    void doitRetablirLeDelaiDAttenteApresLaPrise() {
        // Arrange
        CleVerrou cle = CleVerrou.duTenant("essai", new LocataireId(UUID.randomUUID()));

        // Act
        String delai = transaction.execute(statut -> {
            jdbc.sql("SELECT set_config('lock_timeout', '7s', true)").query().singleRow();
            verrou.prendre(cle, COURTE);
            return jdbc.sql("SELECT current_setting('lock_timeout')").query(String.class).single();
        });

        // Assert
        assertThat(delai).isEqualTo("7s");
    }
}
