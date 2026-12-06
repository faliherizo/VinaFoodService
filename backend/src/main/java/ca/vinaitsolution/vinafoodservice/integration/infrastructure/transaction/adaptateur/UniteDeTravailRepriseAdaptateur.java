package ca.vinaitsolution.vinafoodservice.integration.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.UniteDeTravailReprise;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Transaction Spring du lot : les adaptateurs des modules cibles s'y joignent (propagation par défaut) ; le verrou de ligne du lot
 * tient jusqu'à sa fin. Une exception l'annule entière.
 */
public class UniteDeTravailRepriseAdaptateur implements UniteDeTravailReprise {

    private final TransactionTemplate transaction;

    public UniteDeTravailRepriseAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }
}
