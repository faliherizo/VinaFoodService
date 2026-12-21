package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.OperationsSynchroniseesRepositoryContrat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Deux rejeux simultanés de la même clé (ADR 0102) : un seul applique la saisie, le second attend puis renonce. */
class ReservationCleConcurrentePostgresTest extends IntegrationPostgres {

    private static final int DELAI_SECONDES = 20;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private OperationsSynchroniseesRepository journal;

    @Test
    void doitFaireAttendreLeSecondRejeuPuisLeRefuser() {
        // Arrange
        OperationId cle = new OperationId(UUID.randomUUID());

        // Act
        boolean seconde = pendant(() -> journal.reserver(locataire, OperationsSynchroniseesRepositoryContrat.operation(cle)),
                () -> journal.reserver(locataire, OperationsSynchroniseesRepositoryContrat.operation(cle)));

        // Assert
        assertThat(seconde).isFalse();
    }

    /** Écrit en premier, lance la seconde écriture ailleurs, constate qu'elle attend la validation de la première, puis rend son issue. */
    private <T> T pendant(Runnable premiere, Supplier<T> seconde) {
        CompletableFuture<T> ailleurs = transaction.execute(statut -> {
            premiere.run();
            CompletableFuture<T> autreInstance = CompletableFuture.supplyAsync(seconde);
            assertThatExceptionOfType(TimeoutException.class).isThrownBy(() -> autreInstance.get(500, TimeUnit.MILLISECONDS));
            return autreInstance;
        });
        return ailleurs.orTimeout(DELAI_SECONDES, TimeUnit.SECONDS).join();
    }
}
