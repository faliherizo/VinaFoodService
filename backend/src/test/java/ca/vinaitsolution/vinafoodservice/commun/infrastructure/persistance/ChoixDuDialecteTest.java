package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.dialecte.postgresql.adaptateur.PorteeLocatairePostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.dialecte.postgresql.adaptateur.PorteePlateformePostgresqlAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.postgresql.adaptateur.VerrouTransactionnelPostgresqlAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** ADR 0189 : le dialecte est une donnée de configuration ; sans adaptateur pour le SGBD choisi, aucune portée n'est fournie. */
class ChoixDuDialecteTest {

    private final ApplicationContextRunner contexte = new ApplicationContextRunner()
            .withBean(JdbcClient.class, () -> mock(JdbcClient.class)).withUserConfiguration(Dialectes.class);

    @Test
    void doitRetenirLesAdaptateursPostgresql() {
        // Act
        List<Integer> fournis = adaptateursFournis("postgresql");

        // Assert
        assertThat(fournis).containsExactly(1, 1, 1);
    }

    @Test
    void doitNeRienFournirPourUnSgbdSansAdaptateur() {
        // Act
        List<Integer> fournis = adaptateursFournis("mysql");

        // Assert
        assertThat(fournis).containsExactly(0, 0, 0);
    }

    /** Nombre d'adaptateurs de chaque port quand ce SGBD est configuré. */
    private List<Integer> adaptateursFournis(String sgbd) {
        List<Integer> fournis = new ArrayList<>();
        contexte.withPropertyValues("vinafood.persistance.sgbd=" + sgbd).run(demarre ->
                Stream.of(PorteeLocataire.class, PorteePlateforme.class, VerrouTransactionnel.class)
                        .forEach(port -> fournis.add(demarre.getBeanNamesForType(port).length)));
        return fournis;
    }

    @Configuration
    @Import({PorteeLocatairePostgresqlAdaptateur.class, PorteePlateformePostgresqlAdaptateur.class,
            VerrouTransactionnelPostgresqlAdaptateur.class})
    static class Dialectes {
    }
}
