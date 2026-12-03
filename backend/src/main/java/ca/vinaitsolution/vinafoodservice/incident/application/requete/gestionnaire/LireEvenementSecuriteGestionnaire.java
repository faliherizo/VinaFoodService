package ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireEvenementSecuriteRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;

import java.util.Optional;

/** Fiche d'un événement de sécurité du tenant. */
public class LireEvenementSecuriteGestionnaire {

    private final EvenementSecuriteLecture lecture;

    public LireEvenementSecuriteGestionnaire(EvenementSecuriteLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<EvenementSecuriteVue> traiter(LireEvenementSecuriteRequete requete) {
        return lecture.lire(requete.locataire(), requete.evenement());
    }
}
