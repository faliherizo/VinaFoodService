package ca.vinaitsolution.vinafoodservice.isolation;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** La portée du tenant n'existe que dans une transaction, et sans elle aucune ligne n'est visible (échec fermé). */
class PorteeLocataireTest extends IntegrationPostgres {

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitExigerUneTransaction() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> portee.appliquer(locataire));
    }

    @Test
    void doitNeRienMontrerAuRoleApplicatifSansPortee() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, "
                + "etat_identite) VALUES (?, ?, 'Côté', 'Ève', 'COTE', DATE '1990-01-01', 'PROVISOIRE')")
                .params(locataire, UUID.randomUUID()).update();

        // Act
        Long visibles = transaction.execute(statut -> jdbc.sql("SELECT count(*) FROM patient.patient "
                + "WHERE locataire_id = :locataire").param("locataire", locataire).query(Long.class).single());

        // Assert
        assertThat(visibles).isZero();
    }
}
