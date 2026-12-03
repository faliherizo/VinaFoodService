package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerRolesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;

import java.util.List;

public class ListerRolesGestionnaire {

    private final AccesLecture lecture;

    public ListerRolesGestionnaire(AccesLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<RoleVue> traiter(ListerRolesRequete requete) {
        return lecture.roles(requete.locataire());
    }
}
