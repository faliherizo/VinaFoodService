package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.AviserParCourrielCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.AviserParCourrielGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlertesEmis;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Résumé par courriel des avis émis (VF-59, ADR 0186) : après la validation de l'émission, hors de sa transaction, dans une
 * transaction propre ({@code REQUIRES_NEW}) qui réserve les envois et prépare les courriels ensemble. Un échec n'annule pas les avis,
 * déjà lisibles dans l'application ; il est journalisé (tenant et type d'exception, jamais une adresse).
 */
@Component
public class AvisAlertesEmisEcouteur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(AvisAlertesEmisEcouteur.class);

    private final AviserParCourrielGestionnaire courriels;
    private final TransactionTemplate transaction;

    public AvisAlertesEmisEcouteur(AviserParCourrielGestionnaire courriels, PlatformTransactionManager gestionnaire) {
        this.courriels = courriels;
        this.transaction = new TransactionTemplate(gestionnaire);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void aviser(AvisAlertesEmis evenement) {
        try {
            transaction.executeWithoutResult(statut -> courriels.traiter(new AviserParCourrielCommande(evenement.locataire(),
                    evenement.destinataires())));
        } catch (RuntimeException echec) {
            JOURNAL.warn("Résumé des avis par courriel en échec pour le tenant {} ({})", evenement.locataire().valeur(),
                    echec.getClass().getSimpleName());
        }
    }
}
