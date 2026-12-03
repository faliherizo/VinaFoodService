package ca.vinaitsolution.vinafoodservice.notification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.ListerNotificationsRequete;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.NotificationVue;

/** Boîte d'envoi du tenant, paginée côté serveur (MT-08 a, règle 5). */
public class ListerNotificationsGestionnaire {

    private final NotificationLecture lecture;

    public ListerNotificationsGestionnaire(NotificationLecture lecture) {
        this.lecture = lecture;
    }

    public Page<NotificationVue> traiter(ListerNotificationsRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination());
    }
}
