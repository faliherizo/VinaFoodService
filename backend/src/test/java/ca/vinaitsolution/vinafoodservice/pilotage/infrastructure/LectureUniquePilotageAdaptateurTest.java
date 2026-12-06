package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.InventairesPublies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Une lecture composée du pilotage, une transaction en lecture seule (VF-34b, ADR 0163) sur PostgreSQL réel : les ports publiés s'y
 * joignent, la portée du tenant posée par un port vaut pour les suivants et la RLS reste forcée ; un port en échec qui marque la
 * transaction à annuler n'éteint pas la lecture.
 */
class LectureUniquePilotageAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private LectureUniquePilotage lecture;
    @Autowired
    private InventairesPublies inventaires;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private TransactionTemplate transaction;

    /** Ce que voit le code appelé dans la lecture composée. */
    private record Vu(boolean lectureSeule, Optional<String> nom, String tenant) {
    }

    @Test
    void doitJoindreLesPortsAUneTransactionEnLectureSeuleQuiGardeLaPorteeDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        Vu vu = lecture.lire(() -> {
            inventaires.etats(locataire, Set.of(UUID.randomUUID()));
            return new Vu(TransactionSynchronizationManager.isCurrentTransactionReadOnly(),
                    Optional.ofNullable(TransactionSynchronizationManager.getCurrentTransactionName()),
                    jdbc.sql("SELECT current_setting('app.locataire_id', true)").query(String.class).single());
        });

        // Assert
        assertThat(vu.lectureSeule()).isTrue();
        assertThat(vu.nom()).contains("pilotage.lecture-composee");
        assertThat(vu.tenant()).isEqualTo(locataire.valeur().toString());
    }

    @Test
    void doitNeMontrerQueLesLignesDuTenantDansLaTransactionPartagee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        installer(locataire.valeur(), "CAMP-NORD");
        installer(UUID.randomUUID(), "CAMP-SUD");

        // Act
        Long visibles = lecture.lire(() -> {
            portee.appliquer(locataire);
            return jdbc.sql("SELECT count(*) FROM organisation.installation WHERE code IN ('CAMP-NORD', 'CAMP-SUD')")
                    .query(Long.class).single();
        });

        // Assert
        assertThat(visibles).isEqualTo(1L);
    }

    @Test
    void doitRendreSaLectureQuandUnPortParticipantMarqueLaTransactionAAnnuler() {
        // Act
        String lu = lecture.lire(() -> {
            transaction.executeWithoutResult(statut -> statut.setRollbackOnly());
            return "lu";
        });

        // Assert
        assertThat(lu).isEqualTo("lu");
    }

    private static void installer(UUID locataire, String code) {
        proprietaire().sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau) "
                + "VALUES (?, ?, ?, 'Camp', DATE '2026-01-01', 'America/Toronto')").params(locataire, UUID.randomUUID(), code).update();
    }
}
