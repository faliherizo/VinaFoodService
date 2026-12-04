package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerRelevesLicencesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.IntervalleReleves;

/** Historique des licences du tenant de la session (ENF-16, CA-5) ; un intervalle inversé est refusé (400). */
public class ListerRelevesLicencesGestionnaire {

    private final ReleveLicencesLecture lecture;

    public ListerRelevesLicencesGestionnaire(ReleveLicencesLecture lecture) {
        this.lecture = lecture;
    }

    public Page<ReleveLicencesVue> traiter(ListerRelevesLicencesRequete requete) {
        return lecture.releves(requete.locataire(), new IntervalleReleves(requete.du(), requete.au()), requete.pagination());
    }
}
