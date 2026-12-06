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
 * même clé d'un autre tenant est une autre clé.
 */
public interface OperationsSynchroniseesRepositoryContrat {

    Instant INSTANT = Instant.parse("2026-12-06T12:00:00Z");

    OperationsSynchroniseesRepository journal();

    static OperationRecue operation(OperationId id) {
        return new OperationRecue(id, TypeOperation.COMPTE_INVENTAIRE, new Acteur("chef-essai"), INSTANT.minusSeconds(60), INSTANT);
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
}
