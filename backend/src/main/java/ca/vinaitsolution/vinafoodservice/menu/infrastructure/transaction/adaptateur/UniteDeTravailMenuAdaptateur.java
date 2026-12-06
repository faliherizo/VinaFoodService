package ca.vinaitsolution.vinafoodservice.menu.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.menu.application.port.UniteDeTravailMenu;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Transaction Spring : la décision acceptée et la modification du cycle qu'elle porte s'y joignent (ADR 0143). */
@Component
public class UniteDeTravailMenuAdaptateur implements UniteDeTravailMenu {

    private final TransactionTemplate transaction;

    public UniteDeTravailMenuAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> travail) {
        return transaction.execute(statut -> travail.get());
    }
}
