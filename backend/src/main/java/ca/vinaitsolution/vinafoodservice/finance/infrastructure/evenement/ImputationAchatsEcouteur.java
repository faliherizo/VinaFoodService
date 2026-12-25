package ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.AvenantEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.CommandeAnnulee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.ReceptionAttestee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.FactureSaisie;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Optional;

/**
 * Imputation budgétaire des achats (VF-22, EF-51 ; ADR 0160) : commande envoyée (engagement), avenant (engagement recalculé), commande
 * annulée (engagement libéré ; VF-92, ADR 0206), réception attestée et facture saisie (compte à payer, engagement levé). Hors de la
 * transaction qui publie, après sa validation, dans une transaction propre : un échec de la finance n'annule ni l'envoi, ni
 * l'attestation, ni la saisie ; il est consigné pour reprise (VF-41, ADR 0169). Idempotent : un événement rejoué n'inscrit rien.
 */
@Component
public class ImputationAchatsEcouteur {

    private final ImputationIsoleeAdaptateur transaction;

    public ImputationAchatsEcouteur(ImputationIsoleeAdaptateur transaction) {
        this.transaction = transaction;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void engager(BonDeCommandeEmis evenement) {
        transaction.executer(evenement, new FaitBudgetaire.Achat(evenement.commande(), SourceEcriture.COMMANDE, evenement.commande(),
                Optional.empty()));
    }

    /** Avenant au bon envoyé : l'engagement suit la nouvelle valeur commandée ; l'avenant est le fait qui l'écrit. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void reengager(AvenantEmis evenement) {
        transaction.executer(evenement, new FaitBudgetaire.Achat(evenement.commande(), SourceEcriture.COMMANDE, evenement.avenant(),
                Optional.empty()));
    }

    /** Commande émise annulée : l'engagement tombe à zéro ; l'annulation est le fait qui l'écrit. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void liberer(CommandeAnnulee evenement) {
        transaction.executer(evenement, new FaitBudgetaire.Achat(evenement.commande(), SourceEcriture.COMMANDE, evenement.annulation(),
                Optional.empty()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void constater(ReceptionAttestee evenement) {
        transaction.executer(evenement, new FaitBudgetaire.Achat(evenement.origine().commande(), SourceEcriture.RECEPTION,
                evenement.reception(), Optional.empty()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void facturer(FactureSaisie evenement) {
        transaction.executer(evenement, new FaitBudgetaire.Achat(evenement.commande(), SourceEcriture.FACTURE, evenement.facture(),
                Optional.of(new FaitBudgetaire.Piece(evenement.piece().numero(), evenement.piece().date()))));
    }
}
