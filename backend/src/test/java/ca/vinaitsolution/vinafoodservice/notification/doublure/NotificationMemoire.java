package ca.vinaitsolution.vinafoodservice.notification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.NotificationVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.StatutNotification;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Boîte d'envoi en mémoire, même contrat que l'adaptateur JPA (copies : une modification non enregistrée ne se voit pas). */
public final class NotificationMemoire implements NotificationRepository, NotificationLecture {

    private static final Comparator<Notification> PREPARATION = Comparator.comparing((Notification n) -> n.identite().preparee())
            .thenComparing(n -> n.id().valeur());

    private final Map<NotificationId, Notification> notifications = new LinkedHashMap<>();

    @Override
    public void ajouter(Notification notification) {
        notifications.put(notification.id(), copie(notification));
    }

    @Override
    public List<Notification> enAttente(LocataireId locataire, int limite) {
        return notifications.values().stream().filter(n -> n.identite().locataire().equals(locataire))
                .filter(n -> n.suivi().statut() == StatutNotification.EN_ATTENTE).sorted(PREPARATION).limit(limite)
                .map(NotificationMemoire::copie).toList();
    }

    @Override
    public void mettreAJour(Notification notification) {
        notifications.put(notification.id(), copie(notification));
    }

    @Override
    public Page<NotificationVue> lister(LocataireId locataire, Pagination pagination) {
        List<NotificationVue> du = notifications.values().stream().filter(n -> n.identite().locataire().equals(locataire))
                .sorted(PREPARATION.reversed()).map(NotificationMemoire::vue).toList();
        return new Page<>(du.stream().skip((long) (pagination.page() - 1) * pagination.taille()).limit(pagination.taille()).toList(),
                pagination.page(), pagination.taille(), du.size());
    }

    private static Notification copie(Notification notification) {
        return new Notification(notification.identite(), notification.suivi(), notification.langue(), notification.reference());
    }

    private static NotificationVue vue(Notification notification) {
        Notification.Identite identite = notification.identite();
        Notification.Suivi suivi = notification.suivi();
        return new NotificationVue(identite.id().valeur(), identite.type().name(), identite.destinataire().valeur(), suivi.statut().name(),
                suivi.tentatives(), suivi.motif(), identite.preparee());
    }
}
