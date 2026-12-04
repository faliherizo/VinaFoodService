package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireUtilisateurProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;

import java.util.Optional;

/** Compte provisionné du tenant ; vide s'il est inconnu, inscrit à la main ou d'un autre tenant. */
public class LireUtilisateurProvisionneGestionnaire {

    private final ProvisionnementLecture lecture;

    public LireUtilisateurProvisionneGestionnaire(ProvisionnementLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<UtilisateurProvisionneVue> traiter(LireUtilisateurProvisionneRequete requete) {
        return lecture.utilisateur(requete.locataire(), requete.utilisateur());
    }
}
