package ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.notification.application.commande.AdresserNotificationCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.CourrielsAvisDemandes;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Résumés des avis d'alertes demandés par le pilotage (VF-59, ADR 0186) : une notification par personne consentante, à l'adresse
 * nominative de son compte, dans sa langue, préparée dans la transaction qui a réservé l'envoi ; la boîte d'envoi l'expédie ensuite
 * (au plus 3 tentatives). Le message ne porte ni alerte, ni site, ni nombre d'avis.
 */
@Component
public class CourrielsAvisDemandesEcouteur {

    private final AdresserNotificationGestionnaire adressage;

    public CourrielsAvisDemandesEcouteur(AdresserNotificationGestionnaire adressage) {
        this.adressage = adressage;
    }

    @EventListener
    public void aviser(CourrielsAvisDemandes evenement) {
        evenement.envois().forEach(envoi -> adressage.traiter(new AdresserNotificationCommande(evenement.locataire(),
                TypeNotification.AVIS_ALERTES.name(), envoi.adresse(), Optional.of(envoi.langue()))));
    }
}
