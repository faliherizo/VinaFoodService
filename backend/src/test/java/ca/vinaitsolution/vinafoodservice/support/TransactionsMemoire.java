package ca.vinaitsolution.vinafoodservice.support;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

/** Transactions sans ressource, pour les essais sans base : seules les synchronisations (validation, annulation) comptent. */
public final class TransactionsMemoire extends AbstractPlatformTransactionManager {

    /** Nombre de transactions validées. */
    public int validees;

    @Override
    protected Object doGetTransaction() {
        return new Object();
    }

    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) {
        // Aucune ressource à ouvrir.
    }

    @Override
    protected void doCommit(DefaultTransactionStatus statut) {
        validees++;
    }

    @Override
    protected void doRollback(DefaultTransactionStatus statut) {
        // Aucune ressource à annuler.
    }
}
