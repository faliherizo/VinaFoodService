package ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.PreparerNotificationsCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Réponse du fournisseur par le portail à une demande de crédit ou de charge (EF-43, ADR 0174) : avis préparés pour les destinataires
 * que le tenant désigne, dans la transaction de la réponse. Une réponse consignée par l'acheteur n'avise personne : il vient de la saisir.
 */
@Component
public class ReponseFournisseurDonneeEcouteur {

    private final PreparerNotificationsGestionnaire preparation;

    public ReponseFournisseurDonneeEcouteur(PreparerNotificationsGestionnaire preparation) {
        this.preparation = preparation;
    }

    @EventListener
    public void preparer(ReponseFournisseurDonnee evenement) {
        if (evenement.estParLePortail()) {
            preparation.traiter(new PreparerNotificationsCommande(evenement.locataire(), TypeNotification.REPONSE_FOURNISSEUR.name()));
        }
    }
}
