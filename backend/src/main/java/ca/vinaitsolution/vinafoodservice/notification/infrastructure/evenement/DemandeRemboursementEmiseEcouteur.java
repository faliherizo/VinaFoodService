package ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.DemandeRemboursementEmise;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.AdresserNotificationCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Demande de remboursement émise à l'attestation d'une réception (EF-40, ADR 0130) : avis au courriel du canal du fournisseur, préparé
 * dans la transaction de l'attestation ; sans adresse, la demande n'est lue que dans le portail.
 */
@Component
public class DemandeRemboursementEmiseEcouteur {

    private final AdresserNotificationGestionnaire adressage;

    public DemandeRemboursementEmiseEcouteur(AdresserNotificationGestionnaire adressage) {
        this.adressage = adressage;
    }

    @EventListener
    public void aviser(DemandeRemboursementEmise evenement) {
        evenement.courriel().ifPresent(adresse -> adressage.traiter(new AdresserNotificationCommande(evenement.locataire(),
                TypeNotification.DEMANDE_REMBOURSEMENT.name(), adresse)));
    }
}
