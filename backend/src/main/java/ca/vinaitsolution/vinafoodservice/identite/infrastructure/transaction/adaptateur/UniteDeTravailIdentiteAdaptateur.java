package ca.vinaitsolution.vinafoodservice.identite.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Transaction Spring : les adaptateurs appelés s'y joignent ; le verrou de ligne du compte local tient jusqu'à sa fin. */
public class UniteDeTravailIdentiteAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailIdentiteAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }
}
