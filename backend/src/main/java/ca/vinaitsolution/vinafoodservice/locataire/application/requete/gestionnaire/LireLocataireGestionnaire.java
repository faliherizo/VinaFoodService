package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireLocataireRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;

import java.util.Optional;

public class LireLocataireGestionnaire {

    private final LocataireLecture lecture;

    public LireLocataireGestionnaire(LocataireLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<LocataireVue> traiter(LireLocataireRequete requete) {
        return lecture.parIdentifiant(requete.locataire());
    }
}
