package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerRolesGroupesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;

/** Groupes provisionnés du tenant avec leur nombre de membres et leurs rôles liés, par nom. */
public class ListerRolesGroupesGestionnaire {

    private final FederationLecture lecture;

    public ListerRolesGroupesGestionnaire(FederationLecture lecture) {
        this.lecture = lecture;
    }

    public Page<GroupeRolesVue> traiter(ListerRolesGroupesRequete requete) {
        return lecture.groupes(requete.locataire(), requete.pagination());
    }
}
