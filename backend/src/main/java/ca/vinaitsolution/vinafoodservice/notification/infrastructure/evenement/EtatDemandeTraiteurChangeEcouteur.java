package ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.notification.application.commande.AdresserNotificationCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.EtatDemandeTraiteurChange;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Demande de traiteur passée à un nouvel état par une autre personne que le résident (ADR 0171) : avis à l'adresse qu'il a consentie,
 * préparé dans la transaction de l'écriture ; sans adresse, le résident suit sa demande dans « Mes demandes ». Le message ne porte ni
 * l'état, ni le contenu, ni le motif (ADR 0014, règle 2).
 */
@Component
public class EtatDemandeTraiteurChangeEcouteur {

    private final AdresserNotificationGestionnaire adressage;

    public EtatDemandeTraiteurChangeEcouteur(AdresserNotificationGestionnaire adressage) {
        this.adressage = adressage;
    }

    @EventListener
    public void aviser(EtatDemandeTraiteurChange evenement) {
        evenement.courriel().ifPresent(adresse -> adressage.traiter(new AdresserNotificationCommande(evenement.locataire(),
                TypeNotification.DEMANDE_TRAITEUR.name(), adresse)));
    }
}
