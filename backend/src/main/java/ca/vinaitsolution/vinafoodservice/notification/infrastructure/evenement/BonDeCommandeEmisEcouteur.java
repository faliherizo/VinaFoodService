package ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.AdresserNotificationCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Bon de commande émis (EF-37, ADR 0122) : avis au courriel du canal du fournisseur, préparé dans la transaction de la validation ;
 * sans adresse, le bon n'est rendu que dans le portail.
 */
@Component
public class BonDeCommandeEmisEcouteur {

    private final AdresserNotificationGestionnaire adressage;

    public BonDeCommandeEmisEcouteur(AdresserNotificationGestionnaire adressage) {
        this.adressage = adressage;
    }

    @EventListener
    public void aviser(BonDeCommandeEmis evenement) {
        evenement.courriel().ifPresent(adresse -> adressage.traiter(new AdresserNotificationCommande(evenement.locataire(),
                TypeNotification.BON_DE_COMMANDE.name(), adresse)));
    }
}
