package ca.vinaitsolution.vinafoodservice.portabilite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinafoodservice.portabilite.application.requete.ListerExportsRequete;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportVue;

/** Registre des exports complets du tenant, paginé côté serveur (MT-09 a, CA-4). */
public class ListerExportsGestionnaire {

    private final ExportLecture lecture;

    public ListerExportsGestionnaire(ExportLecture lecture) {
        this.lecture = lecture;
    }

    public Page<ExportVue> traiter(ListerExportsRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination());
    }
}
