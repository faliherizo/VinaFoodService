package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.UniteDeTravail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Transaction Spring : l'enregistrement de la commande et la notification que l'écouteur synchrone du bon émis ajoute à la boîte
 * d'envoi s'y joignent (ADR 0122) ; un échec de l'une annule l'autre.
 */
@Component
public class UniteDeTravailApprovisionnementAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailApprovisionnementAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> travail) {
        return transaction.execute(statut -> travail.get());
    }
}
