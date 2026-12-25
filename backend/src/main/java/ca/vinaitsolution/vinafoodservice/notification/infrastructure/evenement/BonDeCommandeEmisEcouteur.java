package ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.AvenantEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeRenvoye;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.CommandeAnnulee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.AdresserNotificationCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Bon de commande émis (EF-37, ADR 0122), avenant, renvoi ou annulation (VF-92, ADR 0206) : avis au courriel du canal du fournisseur,
 * préparé dans la transaction de l'action ; sans adresse, le bon n'est rendu que dans le portail. L'avis d'un bon ou d'un avenant
 * référence la commande : son échec définitif est signalé à l'approvisionnement (« Envoi en échec »).
 */
@Component
public class BonDeCommandeEmisEcouteur {

    private final AdresserNotificationGestionnaire adressage;

    public BonDeCommandeEmisEcouteur(AdresserNotificationGestionnaire adressage) {
        this.adressage = adressage;
    }

    @EventListener
    public void aviser(BonDeCommandeEmis evenement) {
        adresser(evenement.locataire(), TypeNotification.BON_DE_COMMANDE, evenement.courriel(), new ReferenceAvis(evenement.commande(), 0));
    }

    @EventListener
    public void aviser(AvenantEmis evenement) {
        adresser(evenement.locataire(), TypeNotification.AVENANT_DE_COMMANDE, evenement.courriel(),
                new ReferenceAvis(evenement.commande(), evenement.numero()));
    }

    /** Renvoi : le bon en vigueur, d'origine ou amendé, est de nouveau annoncé. */
    @EventListener
    public void aviser(BonDeCommandeRenvoye evenement) {
        TypeNotification type = evenement.avenant() == 0 ? TypeNotification.BON_DE_COMMANDE : TypeNotification.AVENANT_DE_COMMANDE;
        adresser(evenement.locataire(), type, evenement.courriel(), new ReferenceAvis(evenement.commande(), evenement.avenant()));
    }

    /** Annulation : avis sans suivi d'échec (la commande annulée ne se renvoie pas). */
    @EventListener
    public void aviser(CommandeAnnulee evenement) {
        evenement.courriel().ifPresent(adresse -> adressage.traiter(new AdresserNotificationCommande(evenement.locataire(),
                TypeNotification.COMMANDE_ANNULEE.name(), adresse)));
    }

    private void adresser(LocataireId locataire, TypeNotification type, Optional<String> courriel, ReferenceAvis bon) {
        courriel.ifPresent(adresse -> adressage.traiter(AdresserNotificationCommande.referencee(locataire, type.name(), adresse, bon)));
    }
}
