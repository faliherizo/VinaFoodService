package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerUtilisateursRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;

public class ListerUtilisateursGestionnaire {

    private final AccesLecture lecture;

    public ListerUtilisateursGestionnaire(AccesLecture lecture) {
        this.lecture = lecture;
    }

    public Page<UtilisateurVue> traiter(ListerUtilisateursRequete requete) {
        return lecture.utilisateurs(requete.locataire(), requete.pagination());
    }
}
