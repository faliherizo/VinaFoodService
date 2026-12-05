package ca.vinaitsolution.vinafoodservice.recette.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.recette.application.port.ApresValidation;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Action inscrite à la synchronisation de la transaction Spring : exécutée après sa validation, jamais après une annulation. Une
 * panne de l'action remonte à l'appelant alors que la transaction est déjà validée (ADR 0117 : binaire orphelin, sans ligne).
 */
public class ApresValidationAdaptateur implements ApresValidation {

    @Override
    public void executer(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
