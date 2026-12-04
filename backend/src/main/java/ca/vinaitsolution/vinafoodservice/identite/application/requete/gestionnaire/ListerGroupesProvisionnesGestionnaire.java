package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerGroupesProvisionnesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;

/** Groupes provisionnés du tenant, filtrés par égalité et paginés. */
public class ListerGroupesProvisionnesGestionnaire {

    private final ProvisionnementLecture lecture;

    public ListerGroupesProvisionnesGestionnaire(ProvisionnementLecture lecture) {
        this.lecture = lecture;
    }

    public Page<GroupeProvisionneVue> traiter(ListerGroupesProvisionnesRequete requete) {
        return lecture.groupes(requete.locataire(), requete.criteres());
    }
}
