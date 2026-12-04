package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TransactionPlateforme;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Transaction Spring en portée plateforme : toute exception non vérifiée annule ensemble l'effacement et l'attestation, ou
 * l'inscription et ce que les modules préparent à son annonce (gabarit de référentiels, VF-00b).
 */
@Component
public class TransactionPlateformeAdaptateur implements TransactionPlateforme {

    private final TransactionTemplate transaction;
    private final PorteePlateforme portee;

    public TransactionPlateformeAdaptateur(TransactionTemplate transaction, PorteePlateforme portee) {
        this.transaction = transaction;
        this.portee = portee;
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> {
            portee.appliquer();
            return traitement.get();
        });
    }
}
