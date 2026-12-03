package ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.incident.domaine.evenement.EvenementSecuriteSignale;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.PreparerNotificationsCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Signalement immédiat d'un événement de sécurité (ST-12 a, règle 3) : notifications préparées dans la transaction de la détection. */
@Component
public class EvenementSecuriteSignaleEcouteur {

    private final PreparerNotificationsGestionnaire preparation;

    public EvenementSecuriteSignaleEcouteur(PreparerNotificationsGestionnaire preparation) {
        this.preparation = preparation;
    }

    @EventListener
    public void preparer(EvenementSecuriteSignale evenement) {
        preparation.traiter(new PreparerNotificationsCommande(evenement.locataire(), TypeNotification.EVENEMENT_SECURITE.name()));
    }
}
