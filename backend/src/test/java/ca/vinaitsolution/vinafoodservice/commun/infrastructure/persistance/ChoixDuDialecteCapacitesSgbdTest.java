package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import ca.vinaitsolution.vinafoodservice.audit.application.port.InspectionIsolement;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.isolement.dialecte.postgresql.adaptateur.InspectionIsolementPostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ArchiveTenant;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive.dialecte.postgresql.adaptateur.ArchiveTenantZipPostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Archivage;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Destruction;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.dialecte.postgresql.adaptateur.ArchivagePostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.dialecte.postgresql.adaptateur.DestructionPostgresqlAdaptateur;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Lot 5 de l'ADR 0189 (VF-74) : archivage, destruction, inspection du catalogue et export du tenant ne sont fournis que par leur
 * adaptateur PostgreSQL, retenu par {@code vinafood.persistance.sgbd} ; un SGBD sans adaptateur n'en reçoit aucun.
 */
class ChoixDuDialecteCapacitesSgbdTest {

    private final ApplicationContextRunner contexte = new ApplicationContextRunner()
            .withBean(EntityManager.class, () -> mock(EntityManager.class))
            .withBean(PorteeLocataire.class, () -> mock(PorteeLocataire.class))
            .withBean(JdbcClient.class, () -> mock(JdbcClient.class))
            .withBean(JdbcTemplate.class, () -> new JdbcTemplate(mock(DataSource.class)))
            .withBean(PlatformTransactionManager.class, () -> mock(PlatformTransactionManager.class))
            .withBean(ArchiveTenantZipPostgresqlAdaptateur.Dependances.class, () -> new ArchiveTenantZipPostgresqlAdaptateur.Dependances(
                    mock(PorteeLocataire.class), mock(Horloge.class), JsonMapper.builder().build()))
            .withUserConfiguration(Dialectes.class);

    @Test
    void doitRetenirLesAdaptateursPostgresqlDuLot5() {
        // Act
        List<Integer> fournis = adaptateursFournis("postgresql");

        // Assert
        assertThat(fournis).containsExactly(1, 1, 1, 1);
    }

    @Test
    void doitNeFournirAucunAdaptateurDuLot5PourUnSgbdSansAdaptateur() {
        // Act
        List<Integer> fournis = adaptateursFournis("mysql");

        // Assert
        assertThat(fournis).containsExactly(0, 0, 0, 0);
    }

    /** Nombre d'adaptateurs de chaque port quand ce SGBD est configuré. */
    private List<Integer> adaptateursFournis(String sgbd) {
        List<Integer> fournis = new ArrayList<>();
        contexte.withPropertyValues("vinafood.persistance.sgbd=" + sgbd).run(demarre ->
                Stream.of(Archivage.class, Destruction.class, InspectionIsolement.class, ArchiveTenant.class)
                        .forEach(port -> fournis.add(demarre.getBeanNamesForType(port).length)));
        return fournis;
    }

    @Configuration
    @Import({ArchivagePostgresqlAdaptateur.class, DestructionPostgresqlAdaptateur.class, InspectionIsolementPostgresqlAdaptateur.class,
            ArchiveTenantZipPostgresqlAdaptateur.class})
    static class Dialectes {
    }
}
