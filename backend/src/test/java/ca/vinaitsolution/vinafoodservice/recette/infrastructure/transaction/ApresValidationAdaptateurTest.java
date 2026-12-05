package ca.vinaitsolution.vinafoodservice.recette.infrastructure.transaction;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.transaction.adaptateur.ApresValidationAdaptateur;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ApresValidationAdaptateurTest {

    private final ApresValidationAdaptateur apresValidation = new ApresValidationAdaptateur();
    private final AtomicInteger executions = new AtomicInteger();

    @AfterEach
    void fermerLaSynchronisation() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void doitExecuterAussitotHorsTransaction() {
        // Arrange
        Runnable action = executions::incrementAndGet;

        // Act
        apresValidation.executer(action);

        // Assert
        assertThat(executions).hasValue(1);
    }

    @Test
    void doitAttendreLaValidationDansUneTransaction() {
        // Arrange
        TransactionSynchronizationManager.initSynchronization();

        // Act
        apresValidation.executer(executions::incrementAndGet);

        // Assert
        assertThat(executions).hasValue(0);
        assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(1);
    }

    @Test
    void doitExecuterApresLaValidation() {
        // Arrange
        TransactionSynchronizationManager.initSynchronization();
        apresValidation.executer(executions::incrementAndGet);

        // Act
        valider();

        // Assert
        assertThat(executions).hasValue(1);
    }

    @Test
    void doitIgnorerLActionApresUneAnnulation() {
        // Arrange
        TransactionSynchronizationManager.initSynchronization();
        apresValidation.executer(executions::incrementAndGet);

        // Act
        annuler();

        // Assert
        assertThat(executions).hasValue(0);
    }

    private static void valider() {
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronisation -> synchronisation.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
    }

    private static void annuler() {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(synchronisation -> synchronisation.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
    }
}
