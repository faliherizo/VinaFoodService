package ca.vinaitsolution.vinafoodservice.isolation;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** La portée du tenant n'existe que dans une transaction, et sans elle aucune ligne n'est visible (échec fermé). */
class PorteeLocataireTest extends IntegrationPostgres implements PorteeLocataireContrat {

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private EntityManager entites;

    @Override
    public PorteeLocataire portee() {
        return portee;
    }

    @Override
    public TransactionTemplate transaction() {
        return transaction;
    }

    @Override
    public EntityManager entites() {
        return entites;
    }

    @Test
    void doitNeRienMontrerAuRoleApplicatifSansPortee() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau) "
                + "VALUES (?, ?, 'CAMP-NORD', 'Camp Nord', DATE '2026-01-01', 'America/Toronto')")
                .params(locataire, UUID.randomUUID()).update();

        // Act
        Long visibles = transaction.execute(statut -> jdbc.sql("SELECT count(*) FROM organisation.installation "
                + "WHERE locataire_id = :locataire").param("locataire", locataire).query(Long.class).single());

        // Assert
        assertThat(visibles).isZero();
    }
}
