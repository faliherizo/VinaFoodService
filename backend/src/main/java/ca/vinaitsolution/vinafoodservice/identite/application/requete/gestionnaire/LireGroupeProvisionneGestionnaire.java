package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireGroupeProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;

import java.util.Optional;

/** Groupe provisionné du tenant ; vide s'il est inconnu ou d'un autre tenant. */
public class LireGroupeProvisionneGestionnaire {

    private final ProvisionnementLecture lecture;

    public LireGroupeProvisionneGestionnaire(ProvisionnementLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<GroupeProvisionneVue> traiter(LireGroupeProvisionneRequete requete) {
        return lecture.groupe(requete.locataire(), requete.groupe());
    }
}
