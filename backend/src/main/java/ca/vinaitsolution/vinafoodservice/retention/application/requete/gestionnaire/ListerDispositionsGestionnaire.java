package ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerDispositionsRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DispositionVue;

/** Demandes de disposition du tenant, paginées côté serveur (MT-08 c, règle 4). */
public class ListerDispositionsGestionnaire {

    private final DispositionLecture lecture;

    public ListerDispositionsGestionnaire(DispositionLecture lecture) {
        this.lecture = lecture;
    }

    public Page<DispositionVue> traiter(ListerDispositionsRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination());
    }
}
