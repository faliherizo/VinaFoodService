package ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerAchatCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImputerAchatGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.FactureSaisie;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Optional;

/**
 * Imputation budgétaire des achats (VF-22, EF-51 ; ADR 0160) : commande envoyée (engagement), réception attestée et facture saisie
 * (compte à payer, engagement levé). Hors de la transaction qui publie, après sa validation, dans une transaction propre : un échec de
 * la finance n'annule ni l'envoi, ni l'attestation, ni la saisie. Idempotent : un événement rejoué n'inscrit rien.
 */
@Component
public class ImputationAchatsEcouteur {

    private final ImputerAchatGestionnaire imputation;
    private final ImputationIsoleeAdaptateur transaction;

    public ImputationAchatsEcouteur(ImputerAchatGestionnaire imputation, ImputationIsoleeAdaptateur transaction) {
        this.imputation = imputation;
        this.transaction = transaction;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void engager(BonDeCommandeEmis evenement) {
        transaction.executer(evenement, () -> imputation.traiter(new ImputerAchatCommande(evenement.locataire(), evenement.commande(),
                new ImputerAchatCommande.Fait(SourceEcriture.COMMANDE, evenement.commande(), Optional.empty()))));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void constater(ReceptionAttestee evenement) {
        transaction.executer(evenement, () -> imputation.traiter(new ImputerAchatCommande(evenement.locataire(),
                evenement.origine().commande(), new ImputerAchatCommande.Fait(SourceEcriture.RECEPTION, evenement.reception(),
                Optional.empty()))));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void facturer(FactureSaisie evenement) {
        transaction.executer(evenement, () -> imputation.traiter(new ImputerAchatCommande(evenement.locataire(), evenement.commande(),
                new ImputerAchatCommande.Fait(SourceEcriture.FACTURE, evenement.facture(), Optional.of(new ImputerAchatCommande.Piece(
                        evenement.piece().numero(), evenement.piece().date()))))));
    }
}
