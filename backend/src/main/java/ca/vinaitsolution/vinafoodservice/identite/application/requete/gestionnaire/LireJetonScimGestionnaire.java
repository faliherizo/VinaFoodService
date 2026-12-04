package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;

import java.util.Optional;

/** Jeton SCIM actif du tenant ; vide s'il n'en a pas. */
public class LireJetonScimGestionnaire {

    private final FederationLecture lecture;

    public LireJetonScimGestionnaire(FederationLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<EtatJetonScimVue> traiter(LireJetonScimRequete requete) {
        return lecture.jeton(requete.locataire());
    }
}
