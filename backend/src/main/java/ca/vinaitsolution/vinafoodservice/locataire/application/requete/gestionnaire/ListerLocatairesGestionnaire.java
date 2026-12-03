package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerLocatairesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;

public class ListerLocatairesGestionnaire {

    private final LocataireLecture lecture;

    public ListerLocatairesGestionnaire(LocataireLecture lecture) {
        this.lecture = lecture;
    }

    public Page<LocataireVue> traiter(ListerLocatairesRequete requete) {
        return lecture.lister(requete.pagination());
    }
}
