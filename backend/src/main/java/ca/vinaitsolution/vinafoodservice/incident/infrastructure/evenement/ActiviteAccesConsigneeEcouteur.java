package ca.vinaitsolution.vinafoodservice.incident.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.port.DetectionDifferee;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Détecte un accès anormal à chaque activité surveillée du journal des accès (ADR 0196), une fois l'entrée validée : la détection
 * part hors de la requête, qui n'en attend ni la durée ni l'issue.
 */
@Component
public class ActiviteAccesConsigneeEcouteur {

    private final DetectionDifferee detection;

    public ActiviteAccesConsigneeEcouteur(DetectionDifferee detection) {
        this.detection = detection;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void detecter(ActiviteAccesConsignee activite) {
        detection.confier(new DetecterAccesAnormalCommande(activite.locataire(), activite.sujet(), activite.genre()));
    }
}
