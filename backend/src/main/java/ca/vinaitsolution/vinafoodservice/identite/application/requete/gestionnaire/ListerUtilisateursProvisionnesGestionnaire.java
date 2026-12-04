package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerUtilisateursProvisionnesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;

/** Comptes provisionnés du tenant, filtrés par égalité et paginés (au plus 100 par appel). */
public class ListerUtilisateursProvisionnesGestionnaire {

    private final ProvisionnementLecture lecture;

    public ListerUtilisateursProvisionnesGestionnaire(ProvisionnementLecture lecture) {
        this.lecture = lecture;
    }

    public Page<UtilisateurProvisionneVue> traiter(ListerUtilisateursProvisionnesRequete requete) {
        return lecture.utilisateurs(requete.locataire(), requete.criteres());
    }
}
