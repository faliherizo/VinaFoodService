package ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerPurgesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.PurgeVue;

/** Registre des purges du tenant, paginé côté serveur (MT-08 b, règle 3). */
public class ListerPurgesGestionnaire {

    private final PurgeLecture lecture;

    public ListerPurgesGestionnaire(PurgeLecture lecture) {
        this.lecture = lecture;
    }

    public Page<PurgeVue> traiter(ListerPurgesRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination());
    }
}
