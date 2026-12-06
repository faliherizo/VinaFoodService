package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.UniteDeTravail;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Unité de travail d'une saisie rejouée : une transaction par saisie ({@code REQUIRES_NEW}), que la saisie précédente du lot ait
 * abouti ou non ; une exception métier l'annule entière (clé réservée comprise).
 */
public class UniteDeTravailSynchronisationAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailSynchronisationAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> travail) {
        return transaction.execute(statut -> travail.get());
    }
}
