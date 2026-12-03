package ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.PreparerNotificationsCommande;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;

import java.util.Set;

/** Prépare une notification par destinataire désigné (MT-08 a, règle 2), dans la transaction de l'événement. */
public class PreparerNotificationsGestionnaire {

    private final DestinatairesRepository destinataires;
    private final NotificationRepository notifications;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public PreparerNotificationsGestionnaire(DestinatairesRepository destinataires, NotificationRepository notifications,
                                             GenerateurIdentifiant generateur, Horloge horloge) {
        this.destinataires = destinataires;
        this.notifications = notifications;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    public int traiter(PreparerNotificationsCommande commande) {
        TypeNotification type = TypeNotification.valueOf(commande.type());
        Set<AdresseCourriel> adresses = destinataires.charger(commande.locataire()).pour(type);
        adresses.forEach(adresse -> notifications.ajouter(Notification.preparer(new Notification.Identite(new NotificationId(generateur.nouveau()),
                commande.locataire(), type, adresse, horloge.maintenant()))));
        return adresses.size();
    }
}
