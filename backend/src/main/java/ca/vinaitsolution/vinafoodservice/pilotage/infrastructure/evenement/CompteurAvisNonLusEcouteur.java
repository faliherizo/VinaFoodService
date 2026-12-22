package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlerteLu;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.AvisAlertesEmis;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.flux.adaptateur.FluxAvisNonLusAdaptateur;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Set;

/**
 * Compteur des avis non lus poussé (VF-77, ADR 0194) : après la validation d'une émission ou d'une lecture, le changement est signalé
 * à toutes les instances, dans une transaction propre ({@code REQUIRES_NEW}) que la base livre à sa validation. Un échec n'annule ni
 * l'avis ni sa lecture : le compteur reste relu chaque minute ; il est journalisé (tenant et type d'exception, jamais un sujet). Un
 * signal refusé avant d'atteindre la base (message invalide) est écarté seul : les autres destinataires du lot sont signalés.
 */
@Component
public class CompteurAvisNonLusEcouteur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(CompteurAvisNonLusEcouteur.class);

    private final FluxAvisNonLusAdaptateur flux;
    private final TransactionTemplate transaction;

    public CompteurAvisNonLusEcouteur(FluxAvisNonLusAdaptateur flux, PlatformTransactionManager gestionnaire) {
        this.flux = flux;
        this.transaction = new TransactionTemplate(gestionnaire);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void emis(AvisAlertesEmis evenement) {
        signaler(evenement.locataire(), evenement.destinataires());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void lu(AvisAlerteLu evenement) {
        signaler(evenement.locataire(), Set.of(evenement.destinataire()));
    }

    private void signaler(LocataireId locataire, Set<String> destinataires) {
        try {
            transaction.executeWithoutResult(statut -> destinataires.forEach(destinataire -> signaler(locataire, destinataire)));
        } catch (RuntimeException echec) {
            JOURNAL.warn("Signal du compteur des avis en échec pour le tenant {} ({})", locataire.valeur(),
                    echec.getClass().getSimpleName());
        }
    }

    private void signaler(LocataireId locataire, String destinataire) {
        try {
            flux.signaler(locataire, Set.of(destinataire));
        } catch (IllegalArgumentException invalide) {
            JOURNAL.warn("Signal du compteur des avis écarté pour le tenant {} ({})", locataire.valeur(),
                    invalide.getClass().getSimpleName());
        }
    }
}
