package ca.vinaitsolution.vinafoodservice.isolation;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** ADR 0011 : la portée plateforme n'existe qu'en transaction et ne montre que le registre, jamais une donnée de tenant. */
class PorteePlateformeTest extends IntegrationPostgres {

    @Autowired
    private PorteePlateforme portee;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitExigerUneTransaction() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(portee::appliquer);
    }

    @Test
    void doitMontrerToutLeRegistre() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        Jetons.inscrire(locataire);

        // Act
        Long visibles = transaction.execute(statut -> {
            portee.appliquer();
            return jdbc.sql("SELECT count(*) FROM locataire.locataire WHERE locataire_id = :id").param("id", locataire)
                    .query(Long.class).single();
        });

        // Assert
        assertThat(visibles).isOne();
    }

    @Test
    void doitNeMontrerAucuneDonneeDeTenant() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, "
                + "etat_identite) VALUES (?, ?, 'Côté', 'Ève', 'COTE', DATE '1990-01-01', 'PROVISOIRE')")
                .params(locataire, UUID.randomUUID()).update();

        // Act
        Long visibles = transaction.execute(statut -> {
            portee.appliquer();
            return jdbc.sql("SELECT count(*) FROM patient.patient WHERE locataire_id = :id").param("id", locataire)
                    .query(Long.class).single();
        });

        // Assert
        assertThat(visibles).isZero();
    }
}
