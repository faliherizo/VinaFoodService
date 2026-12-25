package ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.AdresserNotificationCommande;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.LangueCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;

import java.util.Optional;

/**
 * Prépare une notification pour l'adresse portée par l'événement (bon de commande émis, ADR 0122), dans sa transaction : la boîte
 * d'envoi l'expédie ensuite comme les autres (MT-08 a), sans aucune donnée de l'événement dans le message.
 */
public class AdresserNotificationGestionnaire {

    private final NotificationRepository notifications;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public AdresserNotificationGestionnaire(NotificationRepository notifications, GenerateurIdentifiant generateur, Horloge horloge) {
        this.notifications = notifications;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    public NotificationId traiter(AdresserNotificationCommande commande) {
        NotificationId id = new NotificationId(generateur.nouveau());
        Notification.Identite identite = new Notification.Identite(id, commande.locataire(), TypeNotification.valueOf(commande.type()),
                new AdresseCourriel(commande.adresse()), horloge.maintenant());
        Optional<LangueCourriel> langue = commande.langue().flatMap(LangueCourriel::parEtiquette);
        notifications.ajouter(langue.map(choisie -> Notification.preparer(identite, choisie)).orElseGet(() -> Notification.preparer(identite))
                .referencee(commande.reference()));
        return id;
    }
}
