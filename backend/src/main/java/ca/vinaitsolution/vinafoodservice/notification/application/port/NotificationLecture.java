package ca.vinaitsolution.vinafoodservice.notification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.NotificationVue;

/** Boîte d'envoi du tenant, de la plus récente à la plus ancienne. */
public interface NotificationLecture {

    Page<NotificationVue> lister(LocataireId locataire, Pagination pagination);
}
