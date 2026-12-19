package ca.vinaitsolution.vinafoodservice.synchronisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du journal d'idempotence, exécuté contre la doublure et contre PostgreSQL (LSP) : une clé neuve se réserve une fois ; la
 * même clé d'un autre tenant est une autre clé ; la purge (VF-40) efface les clés reçues avant le seuil, les plus anciennes d'abord,
 * dans la borne et le tenant demandés.
 */
public interface OperationsSynchroniseesRepositoryContrat {

    Instant INSTANT = Instant.parse("2026-12-06T12:00:00Z");

    OperationsSynchroniseesRepository journal();

    static OperationRecue operation(OperationId id) {
        return recueLe(id, INSTANT);
    }

    static OperationRecue recueLe(OperationId id, Instant recueLe) {
        return new OperationRecue(id, TypeOperation.PRODUCTION_REPAS, new Acteur("chef-essai"), recueLe.minusSeconds(60), recueLe);
    }

    @Test
    default void doitReserverUneCleNeuve() {
        // Act
        boolean reservee = journal().reserver(new LocataireId(UUID.randomUUID()), operation(new OperationId(UUID.randomUUID())));

        // Assert
        assertThat(reservee).isTrue();
    }

    @Test
    default void doitRefuserUneCleDejaReservee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OperationId cle = new OperationId(UUID.randomUUID());
        journal().reserver(locataire, operation(cle));

        // Act
        boolean seconde = journal().reserver(locataire, operation(cle));

        // Assert
        assertThat(seconde).isFalse();
    }

    @Test
    default void doitDistinguerLesTenants() {
        // Arrange
        OperationId cle = new OperationId(UUID.randomUUID());
        journal().reserver(new LocataireId(UUID.randomUUID()), operation(cle));

        // Act
        boolean autreTenant = journal().reserver(new LocataireId(UUID.randomUUID()), operation(cle));

        // Assert
        assertThat(autreTenant).isTrue();
    }

    @Test
    default void doitPurgerLesClesRecuesAvantLeSeuilLesPlusAnciennesDAbordDansLaBorne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        OperationId plusAncienne = new OperationId(UUID.randomUUID());
        OperationId ancienne = new OperationId(UUID.randomUUID());
        OperationId recente = new OperationId(UUID.randomUUID());
        journal().reserver(locataire, recueLe(ancienne, INSTANT.minusSeconds(7_200)));
        journal().reserver(locataire, recueLe(plusAncienne, INSTANT.minusSeconds(10_800)));
        journal().reserver(locataire, recueLe(recente, INSTANT));

        // Act
        int purgees = journal().purger(locataire, INSTANT.minusSeconds(3_600), 1);

        // Assert
        assertThat(purgees).isEqualTo(1);
        assertThat(journal().reserver(locataire, recueLe(plusAncienne, INSTANT))).isTrue();
        assertThat(journal().reserver(locataire, recueLe(ancienne, INSTANT))).isFalse();
        assertThat(journal().reserver(locataire, recueLe(recente, INSTANT))).isFalse();
    }

    @Test
    default void doitPurgerSeulementLeTenantDemande() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        LocataireId autre = new LocataireId(UUID.randomUUID());
        OperationId cle = new OperationId(UUID.randomUUID());
        journal().reserver(autre, recueLe(cle, INSTANT.minusSeconds(7_200)));

        // Act
        int purgees = journal().purger(locataire, INSTANT, 100);

        // Assert
        assertThat(purgees).isZero();
        assertThat(journal().reserver(autre, recueLe(cle, INSTANT))).isFalse();
    }
}
