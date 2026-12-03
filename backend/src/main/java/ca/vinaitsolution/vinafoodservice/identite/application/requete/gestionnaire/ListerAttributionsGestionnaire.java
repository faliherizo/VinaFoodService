package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerAttributionsRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;

import java.util.List;

/** Attributions d'un utilisateur ; un utilisateur d'un autre tenant répond 404 (CA-3). */
public class ListerAttributionsGestionnaire {

    private final AccesLecture lecture;

    public ListerAttributionsGestionnaire(AccesLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<AttributionVue> traiter(ListerAttributionsRequete requete) {
        lecture.utilisateur(requete.locataire(), requete.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        return lecture.attributions(requete.locataire(), requete.utilisateur());
    }
}
