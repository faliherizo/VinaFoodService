package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.traiteur.application.port.UniteDeTravail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Transaction Spring : l'écriture de la demande et ce que les écouteurs synchrones de ses événements écrivent (notification préparée,
 * sortie d'inventaire) s'y joignent ; un échec de l'un annule l'autre.
 */
@Component
public class UniteDeTravailTraiteurAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailTraiteurAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public void executer(Runnable travail) {
        transaction.executeWithoutResult(statut -> travail.run());
    }
}
