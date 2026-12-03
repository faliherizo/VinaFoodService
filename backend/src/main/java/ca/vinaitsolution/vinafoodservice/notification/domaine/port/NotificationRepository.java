package ca.vinaitsolution.vinafoodservice.notification.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;

import java.util.List;

/** Boîte d'envoi du tenant. */
public interface NotificationRepository {

    void ajouter(Notification notification);

    /** Notifications en attente, les plus anciennes d'abord, au plus {@code limite}. */
    List<Notification> enAttente(LocataireId locataire, int limite);

    void mettreAJour(Notification notification);
}
