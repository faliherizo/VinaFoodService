package ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Transaction Spring d'une écriture de transfert (ADR 0134) : le numéro réservé, la jambe d'inventaire (dont la sérialisation par
 * site rejoint cette transaction, son verrou consultatif étant libéré à sa fin), le transfert et la charge interne réussissent ou
 * échouent ensemble.
 */
@Component
public class UniteDeTravailFinanceAdaptateur implements UniteDeTravailFinance {

    private final TransactionTemplate transaction;

    public UniteDeTravailFinanceAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> travail) {
        return transaction.execute(statut -> travail.get());
    }
}
